package com.courseman.api.common.web;

import jakarta.servlet.http.HttpServletRequest;

/**
 * The client address used for rate limits.
 * <p>Only the TCP peer address is used. Headers such as X-Forwarded-For or CF-Connecting-IP are ignored on purpose:
 * until our own reverse proxy is set up and the server is told to trust only that proxy, a client could send any
 * value and get a fresh limit on every request. When the app is deployed behind a proxy, the proxy setting
 * (server.forward-headers-strategy / trusted proxies) is added together with the deploy, and this method keeps working
 * because the servlet container then rewrites the remote address from the trusted proxy's header.
 */
public final class ClientIp {

    private ClientIp() {
    }

    public static String of(HttpServletRequest request) {
        String addr = request.getRemoteAddr();
        return addr == null ? "unknown" : addr;
    }
}
