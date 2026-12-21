package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.enums.AccountStatusParcel;
import app.deference.embyex.plugin.model.AccountInfoParcel;

/** Result of verifying an account. account is set only when status is CONNECTED. */
parcelable AccountStateParcel {
    AccountStatusParcel status = AccountStatusParcel.UNAVAILABLE;
    @nullable AccountInfoParcel account;
}
