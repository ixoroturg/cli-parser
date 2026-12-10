package ixoroturg.cli;

public class GroupNotAllowedException extends CliParserException {

	
	public GroupNotAllowedException(String message){
		super(message);
	}
	
	// public static final String defaultMessage = "Exception while processing arguments";
	public GroupNotAllowedException(String message, Throwable cause){
		super(message);
		initCause(cause);
	}
}

