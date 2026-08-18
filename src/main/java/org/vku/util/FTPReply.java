package org.vku.util;

public class FTPReply {
    public static final String REPL_200_OK = "200 Command okay.\r\n";
    public static final String REPL_220_SERVICE_READY = "220 Service ready for new user.\r\n";
    public static final String REPL_221_GOODBYE = "221 Service closing control connection. Goodbye.\r\n";
    public static final String REPL_226_TRANSFER_COMPLETE = "226 Closing data connection. Requested file action successful.\r\n";
    public static final String REPL_230_USER_LOGGED_IN = "230 User logged in, proceed.\r\n";
    public static final String REPL_331_NEED_PASSWORD = "331 User name okay, need password.\r\n";
    public static final String REPL_425_CANT_OPEN_DATA = "425 Can't open data connection.\r\n";
    public static final String REPL_500_SYNTAX_ERROR = "500 Syntax error, command unrecognized.\r\n";
    public static final String REPL_502_NOT_IMPLEMENTED = "502 Command not implemented.\r\n";
    public static final String REPL_530_NOT_LOGGED_IN = "530 Not logged in.\r\n";
    public static final String REPL_550_FILE_NOT_FOUND = "550 Requested action not taken. File unavailable.\r\n";
}