package com.aravind.ledger.demo;

/** Just enough JSON for the demo's requests and responses. */
final class Json {
    private final StringBuilder sb = new StringBuilder("{");
    private boolean first = true;

    Json text(String key, Object value) {
        return value == null ? this : raw(key, quote(value.toString()));
    }

    Json num(String key, Object value) {
        return value == null ? this : raw(key, value.toString());
    }

    Json raw(String key, String json) {
        if (!first) {
            sb.append(',');
        }
        first = false;
        sb.append(quote(key)).append(':').append(json);
        return this;
    }

    String end() { return sb.append('}').toString(); }

    static native String quote(String s) /*-{ return JSON.stringify(s); }-*/;

    /** A string field of a JSON object, or null. */
    static native String str(String json, String key) /*-{
        var v = JSON.parse(json || '{}')[key];
        return (v === undefined || v === null) ? null : String(v);
    }-*/;
}
