package com.aravind.ledger.demo;

import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.LedgerEntry;
import com.aravind.ledger.entity.ReconciliationRun;
import com.aravind.ledger.entity.Transfer;

/** Sets the private id and version fields, the way Hibernate does by reflection. */
final class Rows {

    private Rows() { }

    static Account copy(Account a) {
        Account c = new Account(a.getAccountNumber(), a.getOwnerName(), a.getBalance());
        c.setStatus(a.getStatus());
        setId(c, a.getId());
        setVersion(c, a.getVersion());
        copyCreatedAt(c, a);
        return c;
    }

    static native void setId(Account e, Long id) /*-{
        e.@com.aravind.ledger.entity.Account::id = id;
    }-*/;

    static native void setVersion(Account e, Long version) /*-{
        e.@com.aravind.ledger.entity.Account::version = version;
    }-*/;

    static native void copyCreatedAt(Account to, Account from) /*-{
        to.@com.aravind.ledger.entity.Account::createdAt = from.@com.aravind.ledger.entity.Account::createdAt;
    }-*/;

    static native void setId(Transfer e, Long id) /*-{
        e.@com.aravind.ledger.entity.Transfer::id = id;
    }-*/;

    static native void setId(LedgerEntry e, Long id) /*-{
        e.@com.aravind.ledger.entity.LedgerEntry::id = id;
    }-*/;

    static native void setId(ReconciliationRun e, Long id) /*-{
        e.@com.aravind.ledger.entity.ReconciliationRun::id = id;
    }-*/;
}
