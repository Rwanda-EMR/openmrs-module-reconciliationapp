package org.openmrs.module.reconciliationapp.model;

/**
 * One explanation for a Bill Report vs Insurance Report total difference, as a message code plus arguments.
 */
public class MismatchReason {

	private final String code;
	private final Object[] args;

	public MismatchReason(String code, Object... args) {
		this.code = code;
		this.args = args == null ? new Object[0] : args;
	}

	public String getCode() {
		return code;
	}

	public Object[] getArgs() {
		return args;
	}
}
