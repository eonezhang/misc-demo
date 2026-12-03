package dev.microkernel.api;

import org.pf4j.ExtensionPoint;

public interface GreetingExtension extends ExtensionPoint {
	String greet();
}