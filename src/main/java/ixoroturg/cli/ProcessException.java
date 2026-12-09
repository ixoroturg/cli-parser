package ixoroturg.cli;

public class ProcessException extends CliParserException {

	public ProcessException(String message){
		super(message);
	}
	
	public static final String defaultMessage = "Exception while processing arguments";
	public ProcessException(String message, Throwable cause){
		super(message);
		initCause(cause);
	}
	public ProcessException(Throwable cause){
		super(defaultMessage);
		initCause(cause);
	}

}

