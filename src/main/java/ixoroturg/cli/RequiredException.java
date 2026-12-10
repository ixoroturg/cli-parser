package ixoroturg.cli;

public class RequiredException extends CliParserException {

	public RequiredException(String message){
		super(message);
	}
	
	public static final String defaultMessage = "Exception while processing arguments";
	public RequiredException(String message, Throwable cause){
		super(message);
		initCause(cause);
	}
	public RequiredException(Throwable cause){
		super(defaultMessage);
		initCause(cause);
	}

}


