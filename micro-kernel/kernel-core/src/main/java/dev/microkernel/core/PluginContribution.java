package dev.microkernel.core;

@FunctionalInterface
public interface PluginContribution {
	default void activate() {
	}

	default boolean hasCommittedChanges() {
		return false;
	}

	void revoke();
}