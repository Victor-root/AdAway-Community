package org.adaway.vpn

enum class VpnStatus {
    STOPPED,
    STARTING,
    RUNNING,

    /** Running, but the DNS over HTTPS server does not take a connection on this network. */
    DNS_UNREACHABLE,

    /**
     * Running, but the app has no network access, turned off in its Android settings: neither the DNS
     * over HTTPS server nor the DNS of the network answer it, while the network reaches the Internet.
     */
    APP_NETWORK_BLOCKED,

    /** Running on the DNS servers of the network, as the user accepted while the DNS over HTTPS server is unreachable. */
    DNS_FALLBACK,

    /** Running on the custom DNS servers, as the user accepted while the DNS over HTTPS server is unreachable. */
    DNS_FALLBACK_CUSTOM,
    WAITING_FOR_NETWORK,
    RECONNECTING,

    /** Stopped because Android no longer lets the app create a VPN until the user agrees again. */
    CONSENT_REQUIRED,
    ;

    /** Whether the service runs, in the foreground, in this status. */
    fun isServiceAlive() =
        this == STARTING || this == RUNNING || this == DNS_UNREACHABLE || this == APP_NETWORK_BLOCKED || this == DNS_FALLBACK || this == DNS_FALLBACK_CUSTOM || this == WAITING_FOR_NETWORK || this == RECONNECTING
}
