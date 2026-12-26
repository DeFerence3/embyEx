package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.model.MediaItemParcel;

/** One page of items. Keep pages small: a Binder transaction is limited to about 1 MB. */
parcelable ItemPageParcel {
    @nullable MediaItemParcel[] items;
    /** Items available across all pages. -1 means unknown. */
    int totalCount = -1;
}
