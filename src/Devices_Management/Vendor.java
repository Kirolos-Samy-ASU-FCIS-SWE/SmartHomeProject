package Devices_Management;

/** Fixed vendor families; the PDF requires several vendors, not runtime plugins. */
public enum Vendor {
    HUE("Philips Hue"),
    NEST("Nest"),
    GENERIC("Generic");

    private final String displayName;

    Vendor(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
