package me.tinyoverflow.bookbinder.api.xml;

/** Something is wrong in an XML file. The message names the file and the line. */
public final class XmlException extends RuntimeException {
    private final String problem;

    XmlException(Place place, String problem) {
        super(place + ": " + problem);
        this.problem = problem;
    }

    XmlException(Place place, String problem, Throwable cause) {
        this(place, problem);
        initCause(cause);
    }

    /** Without file and line. */
    public String getProblem() {
        return problem;
    }

    /** @param line 0 if the whole file is meant */
    record Place(String file, int line) {
        @Override
        public String toString() {
            return line < 1 ? file : file + ", line " + line;
        }
    }
}
