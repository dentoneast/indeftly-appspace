/**
 * Servlet filters. {@link indeftly.appspace.filter.BearerTokenFilter} is the entry point for client requests and
 * denies by default. {@link indeftly.appspace.filter.AdminUiGateFilter} hides the Wicket UI unless the Admin UI profile
 * is active. {@link indeftly.appspace.filter.AdminAppspaceFilter} re-checks the Admin UI appspace selection, and
 * {@link indeftly.appspace.filter.AppCookieAttributesFilter} sets the cookie attributes.
 */
package indeftly.appspace.filter;
