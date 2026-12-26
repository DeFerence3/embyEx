package app.deference.embyex.plugin.service;

/**
 * Signals from a plugin to EmbyEx. Both are hints: EmbyEx reloads data or
 * verifies the account again. They may be dropped under load.
 */
oneway interface IPluginEvents {
    /** Something in the account changed on the server, for example progress or favorites. */
    void onChanged(String accountId) = 0;

    /** The account can no longer be used until the user signs in again. */
    void onAccountInvalid(String accountId) = 1;
}
