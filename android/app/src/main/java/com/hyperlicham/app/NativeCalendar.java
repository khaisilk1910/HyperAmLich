package com.hyperlicham.app;

import java.nio.charset.StandardCharsets;

/** Stable JNI C-ABI bridge: all calendar, event validation and recurrence logic is Rust. */
public final class NativeCalendar {
    static {
        loadLibraryOrExplain("hypercalendar");
        loadLibraryOrExplain("hyperbridge");
    }

    /** Include the library name in the exception so startup failures are actionable. */
    private static void loadLibraryOrExplain(String library) {
        try {
            System.loadLibrary(library);
        } catch (UnsatisfiedLinkError error) {
            UnsatisfiedLinkError detail = new UnsatisfiedLinkError(
                "Không nạp được lib" + library + ".so: " + error.getMessage());
            detail.initCause(error);
            throw detail;
        }
    }
    private NativeCalendar() {}
    public static native String dayJson(int year,int month,int day);
    public static native String monthJson(int year,int month);
    public static native String convertJson(int day,int month,int year,int leapMode);
    public static native String rangeJson(int year,int month,int day,int count);

    // Java UTF-8 byte[] is used instead of JNI Modified UTF-8 for correct emoji support.
    private static native byte[] normalizeStateNative(byte[] json);
    private static native byte[] scheduleNative(byte[] json,int year,int month,int day,int days);
    private static String text(byte[] raw){
        return raw==null?"{\"ok\":false,\"error\":\"Không thể xử lý dữ liệu\"}":new String(raw,StandardCharsets.UTF_8);
    }
    public static String normalizeStateJson(String json){
        return text(normalizeStateNative(json.getBytes(StandardCharsets.UTF_8)));
    }
    public static String scheduleJson(String json,int year,int month,int day,int days){
        return text(scheduleNative(json.getBytes(StandardCharsets.UTF_8),year,month,day,days));
    }
}
