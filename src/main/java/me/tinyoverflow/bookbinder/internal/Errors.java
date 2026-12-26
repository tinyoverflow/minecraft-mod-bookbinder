package me.tinyoverflow.bookbinder.internal;

/** For everything that runs the code of other mods. They can throw anything, Kotlin does not even know checked exceptions. */
public final class Errors {
    private Errors() {}

    /** Whether the game itself is in trouble, for example without memory. Such an error must not be swallowed. */
    public static boolean isFatal(Throwable error) {
        return error instanceof VirtualMachineError && !(error instanceof StackOverflowError);
    }
}
