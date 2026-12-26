package io.github.trysac.ktor_hashchain_audit_log

/**
 * Base error of the audit log library.
 *
 * Every error the library raises for invalid input or configuration is an [IllegalArgumentException]
 * that carries a stable, machine-readable [code]. Messages never contain the rejected input.
 *
 * @property code stable machine-readable error code, for example `LOG_FULL`
 */
public open class AuditLogException(
    public val code: String,
    message: String,
) : IllegalArgumentException(message)
