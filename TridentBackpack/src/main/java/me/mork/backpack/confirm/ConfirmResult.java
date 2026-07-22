package me.mork.backpack.confirm;

public enum ConfirmResult {

    CONFIRM,
    CANCEL;

    public boolean isConfirm() {
        return this == CONFIRM;
    }

    public boolean isCancel() {
        return this == CANCEL;
    }
}
