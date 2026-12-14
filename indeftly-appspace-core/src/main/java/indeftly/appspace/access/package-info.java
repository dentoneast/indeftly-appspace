/**
 * Access decisions and their storage. {@link indeftly.appspace.access.AppspaceAccessGate} decides whether a verified
 * user may send a request for an appspace, and audits every decision. {@link indeftly.appspace.access.AppspaceAccessStore}
 * is the data port, with {@link indeftly.appspace.access.JdbcAppspaceAccessStore} as its PostgreSQL implementation.
 */
package indeftly.appspace.access;
