package dev.senko.ui;

import net.minecraft.util.profiling.Profiler;

/**
 * Named profiler sections, so Senkō UI shows up by name in the F3+1 pie chart ("senkoui", then one slice per element)
 * instead of inside "unspecified".
 */
final class Prof {
	static void push(String name) { Profiler.get().push(name); }
	static void pop() { Profiler.get().pop(); }

	private Prof() {}
}
