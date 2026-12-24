package com.aravind.ledger.demo;

import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.entity.ExternalStatementRecord;
import com.aravind.ledger.entity.LedgerEntry;
import com.google.gwt.core.client.EntryPoint;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Starts the ledger with sample accounts and hands the page three functions to call. */
public class DemoEntryPoint implements EntryPoint {
    private static final Api API = new Api();
    private static int batchRows;

    @Override
    public void onModuleLoad() {
        open("ACC-1001", "Asha Menon", "50000.00");
        open("ACC-1002", "Ravi Kumar", "20000.00");
        open("ACC-1003", "Sunrise Stationers", "12500.00");
        open("ACC-1004", "Meera Iyer", "8000.00");
        API.call("PUT", "/api/accounts/4", "{\"ownerName\":\"Meera Iyer\",\"status\":\"FROZEN\"}");
        API.call("POST", "/api/transfers", "{\"fromAccountId\":1,\"toAccountId\":3,\"amount\":\"1250.00\",\"memo\":\"Invoice 118\"}");
        export();
    }

    private static void open(String number, String owner, String balance) {
        API.call("POST", "/api/accounts", new Json().text("accountNumber", number)
                .text("ownerName", owner).num("openingBalance", balance).end());
    }

    static String call(String method, String path, String body) { return API.call(method, path, body); }

    static String race(int from, int to, String amount, int clients) {
        return Race.run(API, Long.valueOf(from), Long.valueOf(to), amount, clients);
    }

    /** Adds settled transfers plus the bank's statement for them, with a few rows wrong or missing on purpose. */
    static int seed(int rows) {
        if (batchRows == 0) {
            for (int i = 1; i <= rows; i++) {
                long transferId = 1_000_000L + i;
                BigDecimal amount = BigDecimal.valueOf(100 + (i * 37L) % 9000);
                Db.entries.add(new LedgerEntry(901L, transferId, EntryType.DEBIT, amount, BigDecimal.ZERO));
                Db.entries.add(new LedgerEntry(902L, transferId, EntryType.CREDIT, amount, BigDecimal.ZERO));
                if (i % 1250 == 0) {
                    continue; // the bank never reported this one
                }
                BigDecimal reported = i % 2000 == 0 ? amount.add(BigDecimal.TEN) : amount;
                Db.statementByReference.put(transferId, new ExternalStatementRecord(transferId, reported, LocalDate.now()));
            }
            // The visitor's own transfers are also on the bank's statement.
            for (LedgerEntry e : Db.entries) {
                if (e.getType() == EntryType.CREDIT && e.getTransferId() < 1_000_000L) {
                    Db.statementByReference.put(e.getTransferId(),
                            new ExternalStatementRecord(e.getTransferId(), e.getAmount(), LocalDate.now()));
                }
            }
            batchRows = rows;
        }
        return batchRows;
    }

    private static native void export() /*-{
        $wnd.ledger = {
            call: $entry(function (method, path, body) {
                return JSON.parse(@com.aravind.ledger.demo.DemoEntryPoint::call(*)(method, path, body ? JSON.stringify(body) : null));
            }),
            race: $entry(function (from, to, amount, clients) {
                return JSON.parse(@com.aravind.ledger.demo.DemoEntryPoint::race(*)(from, to, String(amount), clients));
            }),
            seed: $entry(function (rows) {
                return @com.aravind.ledger.demo.DemoEntryPoint::seed(*)(rows);
            })
        };
        if ($wnd.onLedgerReady) {
            $wnd.onLedgerReady($wnd.ledger);
        }
    }-*/;
}
