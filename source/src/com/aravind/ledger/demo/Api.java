package com.aravind.ledger.demo;

import com.aravind.ledger.controller.AccountController;
import com.aravind.ledger.controller.ReconciliationController;
import com.aravind.ledger.controller.StatementController;
import com.aravind.ledger.controller.TransferController;
import com.aravind.ledger.dto.AccountResponse;
import com.aravind.ledger.dto.CreateAccountRequest;
import com.aravind.ledger.dto.CreateTransferRequest;
import com.aravind.ledger.dto.ReconciliationRunResponse;
import com.aravind.ledger.dto.StatementEntryResponse;
import com.aravind.ledger.dto.StatementSummaryResponse;
import com.aravind.ledger.dto.TransferResponse;
import com.aravind.ledger.dto.UpdateAccountRequest;
import com.aravind.ledger.entity.AccountStatus;
import com.aravind.ledger.entity.ReconciliationStrategy;
import com.aravind.ledger.exception.AccountNotActiveException;
import com.aravind.ledger.exception.AccountNotFoundException;
import com.aravind.ledger.exception.ApiError;
import com.aravind.ledger.exception.DuplicateAccountNumberException;
import com.aravind.ledger.exception.GlobalExceptionHandler;
import com.aravind.ledger.exception.InsufficientBalanceException;
import com.aravind.ledger.service.StatementService;
import com.aravind.ledger.service.TransferService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;

/** Routes a method + path to the project's controllers, as Spring MVC does from the annotations. */
final class Api {
    private final GlobalExceptionHandler errors = new GlobalExceptionHandler();
    private final AccountController accounts;
    private final StatementController statements;
    final TransferController transfers;
    private final ReconciliationController reconciliation;

    Api() {
        Repositories.Accounts accountRepository = new Repositories.Accounts();
        Repositories.Transfers transferRepository = new Repositories.Transfers();
        Repositories.Entries entryRepository = new Repositories.Entries();
        Proxies.Accounts accountService = new Proxies.Accounts(accountRepository);
        TransferService transferService = new TransferService(
                new Proxies.Attempts(accountRepository, transferRepository, entryRepository), transferRepository);
        accounts = new AccountController(accountService);
        statements = new StatementController(new StatementService(entryRepository, accountService));
        transfers = new TransferController(transferService);
        reconciliation = new ReconciliationController(new Proxies.Reconciliation(
                entryRepository, new Repositories.Statements(), new Repositories.Runs()));
    }

    /** One HTTP exchange: status, reason and JSON body, plus what the store did. */
    String call(String method, String path, String body) {
        Db.queries = 0;
        Db.commits = 0;
        Db.rollbacks = 0;
        HttpStatus status;
        String json;
        try {
            ResponseEntity<String> ok = route(method, path, body);
            status = ok.getStatusCode();
            json = ok.getBody();
        } catch (RuntimeException ex) {
            ResponseEntity<ApiError> failed = handle(ex);
            status = failed.getStatusCode();
            json = error(failed.getBody());
        }
        return new Json().num("status", status.value()).text("reason", status.getReasonPhrase())
                .raw("body", json == null ? "null" : json)
                .num("queries", Db.queries).num("commits", Db.commits).num("rollbacks", Db.rollbacks).end();
    }

    private ResponseEntity<String> route(String method, String path, String body) {
        String query = "";
        int q = path.indexOf('?');
        if (q >= 0) {
            query = path.substring(q + 1);
            path = path.substring(0, q);
        }
        String[] p = path.substring("/api/".length()).split("/");
        Long id = p.length > 1 && !"runs".equals(p[1]) ? Long.valueOf(p[1]) : null;

        if ("accounts".equals(p[0])) {
            if (id == null) {
                return "POST".equals(method)
                        ? convert(accounts.createAccount(Validate.accountRequest(body)), Api::account)
                        : ok(array(accounts.listAccounts(), Api::account));
            }
            if (p.length == 2) {
                if ("PUT".equals(method)) {
                    return ok(account(accounts.updateAccount(id, Validate.updateRequest(body))));
                }
                if ("DELETE".equals(method)) {
                    return convert(accounts.closeAccount(id), v -> null);
                }
                return ok(account(accounts.getAccount(id)));
            }
            if ("balance".equals(p[2])) {
                return ok(accounts.getBalance(id).toString());
            }
            Instant from = Instant.ofEpochMilli(0);
            Instant to = Instant.now();
            if (p.length == 4) {
                return ok(summary(statements.getSummary(id, from, to)));
            }
            Page<StatementEntryResponse> page = statements.getStatement(id, from, to, new Pageable(0, size(query)));
            return ok(new Json().raw("content", array(page.getContent(), Api::entry)).num("number", page.getNumber())
                    .num("size", page.getSize()).num("totalElements", page.getTotalElements()).end());
        }
        if ("transfers".equals(p[0])) {
            if ("POST".equals(method)) {
                return convert(transfers.createTransfer(Validate.transferRequest(body)), Api::transfer);
            }
            return id == null ? ok(array(transfers.listTransfers(), Api::transfer)) : ok(transfer(transfers.getTransfer(id)));
        }
        if ("POST".equals(method)) {
            ReconciliationStrategy strategy = query.contains("NAIVE")
                    ? ReconciliationStrategy.NAIVE : ReconciliationStrategy.INDEXED_JOIN;
            return convert(reconciliation.runReconciliation(strategy), Api::run);
        }
        return p.length > 2 ? ok(run(reconciliation.getRun(Long.valueOf(p[2])))) : ok(array(reconciliation.listRuns(), Api::run));
    }

    /** Picks the project's @ExceptionHandler method for the exception type. */
    private ResponseEntity<ApiError> handle(RuntimeException ex) {
        if (ex instanceof AccountNotFoundException) {
            return errors.handleNotFound((AccountNotFoundException) ex);
        } else if (ex instanceof InsufficientBalanceException) {
            return errors.handleInsufficientBalance((InsufficientBalanceException) ex);
        } else if (ex instanceof AccountNotActiveException) {
            return errors.handleAccountNotActive((AccountNotActiveException) ex);
        } else if (ex instanceof DuplicateAccountNumberException) {
            return errors.handleDuplicate((DuplicateAccountNumberException) ex);
        } else if (ex instanceof ObjectOptimisticLockingFailureException) {
            return errors.handleOptimisticLock((ObjectOptimisticLockingFailureException) ex);
        } else if (ex instanceof MethodArgumentNotValidException) {
            return errors.handleValidation((MethodArgumentNotValidException) ex);
        }
        HttpStatus status = ex instanceof NumberFormatException
                ? HttpStatus.BAD_REQUEST : HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status).body(new ApiError(status.value(), status.getReasonPhrase(), ex.getMessage()));
    }

    /** The checks behind @Valid: @NotNull, @NotBlank and @DecimalMin on the request classes. */
    static final class Validate {
        static CreateAccountRequest accountRequest(String json) {
            CreateAccountRequest r = new CreateAccountRequest();
            r.setAccountNumber(notBlank(json, "accountNumber"));
            r.setOwnerName(notBlank(json, "ownerName"));
            r.setOpeningBalance(decimal(json, "openingBalance", "0.00", "opening balance cannot be negative"));
            return r;
        }

        static UpdateAccountRequest updateRequest(String json) {
            UpdateAccountRequest r = new UpdateAccountRequest();
            r.setOwnerName(notBlank(json, "ownerName"));
            String status = Json.str(json, "status");
            r.setStatus(status == null ? null : AccountStatus.valueOf(status));
            return r;
        }

        static CreateTransferRequest transferRequest(String json) {
            CreateTransferRequest r = new CreateTransferRequest();
            r.setFromAccountId(Long.valueOf(notNull(json, "fromAccountId")));
            r.setToAccountId(Long.valueOf(notNull(json, "toAccountId")));
            r.setAmount(decimal(json, "amount", "0.01", "transfer amount must be positive"));
            r.setMemo(Json.str(json, "memo"));
            return r;
        }

        private static String notNull(String json, String field) {
            String v = Json.str(json, field);
            if (v == null) {
                throw new MethodArgumentNotValidException(field, "must not be null");
            }
            return v;
        }

        private static String notBlank(String json, String field) {
            String v = Json.str(json, field);
            if (v == null || v.trim().isEmpty()) {
                throw new MethodArgumentNotValidException(field, "must not be blank");
            }
            return v;
        }

        private static BigDecimal decimal(String json, String field, String min, String message) {
            BigDecimal v = new BigDecimal(notNull(json, field));
            if (v.compareTo(new BigDecimal(min)) < 0) {
                throw new MethodArgumentNotValidException(field, message);
            }
            return v;
        }
    }

    private static int size(String query) {
        int i = query.indexOf("size=");
        return i < 0 ? 20 : Integer.parseInt(query.substring(i + 5).split("&")[0]);
    }

    private static ResponseEntity<String> ok(String json) {
        return ResponseEntity.status(HttpStatus.OK).body(json);
    }

    private static <T> ResponseEntity<String> convert(ResponseEntity<T> r, Function<T, String> json) {
        return ResponseEntity.status(r.getStatusCode()).body(json.apply(r.getBody()));
    }

    private static <T> String array(List<T> items, Function<T, String> json) {
        StringBuilder sb = new StringBuilder("[");
        for (T item : items) {
            sb.append(sb.length() > 1 ? "," : "").append(json.apply(item));
        }
        return sb.append(']').toString();
    }

    private static String account(AccountResponse a) {
        return new Json().num("id", a.getId()).text("accountNumber", a.getAccountNumber())
                .text("ownerName", a.getOwnerName()).num("balance", a.getBalance())
                .text("status", a.getStatus()).text("createdAt", a.getCreatedAt()).end();
    }

    private static String transfer(TransferResponse t) {
        return new Json().num("id", t.getId()).num("fromAccountId", t.getFromAccountId())
                .num("toAccountId", t.getToAccountId()).num("amount", t.getAmount()).text("memo", t.getMemo())
                .text("status", t.getStatus()).text("createdAt", t.getCreatedAt()).end();
    }

    private static String entry(StatementEntryResponse e) {
        return new Json().num("id", e.getId()).num("transferId", e.getTransferId()).text("type", e.getType())
                .num("amount", e.getAmount()).num("balanceAfter", e.getBalanceAfter())
                .text("createdAt", e.getCreatedAt()).end();
    }

    private static String summary(StatementSummaryResponse s) {
        return new Json().num("accountId", s.getAccountId()).text("from", s.getFrom()).text("to", s.getTo())
                .num("totalDebits", s.getTotalDebits()).num("totalCredits", s.getTotalCredits()).end();
    }

    private static String run(ReconciliationRunResponse r) {
        return new Json().num("id", r.getId()).num("totalLedgerRecords", r.getTotalLedgerRecords())
                .num("matchedRecords", r.getMatchedRecords()).num("breakCount", r.getBreakCount())
                .num("durationMs", r.getDurationMs()).text("status", r.getStatus())
                .text("startedAt", r.getStartedAt()).end();
    }

    private static String error(ApiError e) {
        return new Json().text("timestamp", e.getTimestamp()).num("status", e.getStatus())
                .text("error", e.getError()).text("message", e.getMessage()).end();
    }
}
