package com.aravind.ledger.demo;

import com.aravind.ledger.dto.CreateTransferRequest;

import java.math.BigDecimal;

/**
 * Overlaps several transfers on one account. A page has a single thread, so
 * requests are interleaved instead: just before one request commits, others
 * are let in. They read the same version, and whoever commits second is
 * rejected and retried by the project's own TransferService.
 */
final class Race {
    private static int current = -1;
    private static int next;
    private static StringBuilder events;
    private static Long watched;

    private Race() { }

    static String run(Api api, Long from, Long to, String amount, int clients) {
        next = 0;
        watched = from;
        events = new StringBuilder("[");
        Db.commits = 0;
        Db.rollbacks = 0;
        Thread.sleptMillis = 0;
        Proxies.Attempts.attempts = 0;
        int[] failed = {0};

        Runnable client = () -> {
            int me = next++;
            int outer = current;
            current = me;
            CreateTransferRequest request = new CreateTransferRequest();
            request.setFromAccountId(from);
            request.setToAccountId(to);
            request.setAmount(new BigDecimal(amount));
            request.setMemo("Request " + (me + 1));
            try {
                api.transfers.createTransfer(request);
            } catch (RuntimeException ex) {
                failed[0]++;
                log("failed");
            }
            current = outer;
        };
        Db.beforeCommit = () -> {
            while (next < clients && Math.random() < 0.7) {
                client.run();
            }
        };
        while (next < clients) {
            client.run();
        }
        Db.beforeCommit = null;
        int attempts = Proxies.Attempts.attempts;
        return new Json().num("clients", clients).num("attempts", attempts)
                .num("conflicts", attempts - Db.commits).num("commits", Db.commits).num("failed", failed[0])
                .num("sleptMs", Thread.sleptMillis).raw("events", events.append(']').toString()).end();
    }

    static void log(String what) {
        if (current < 0 || events == null) {
            return;
        }
        events.append(events.length() > 1 ? "," : "").append(new Json().num("client", current + 1)
                .text("what", what).num("version", Db.accounts.get(watched).getVersion()).end());
    }
}
