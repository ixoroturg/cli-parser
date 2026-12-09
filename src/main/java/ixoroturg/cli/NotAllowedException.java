package ixoroturg.cli;

public class NotAllowedException extends CliParserException {

	public NotAllowedException(String message){
		super(message);
	}
	
	// public static final String defaultMessage = "Exception while processing arguments";
	public NotAllowedException(String message, Throwable cause){
		super(message);
		initCause(cause);
	}
	// public NotAllowedException(Throwable cause){
	// 	super(defaultMessage);
	// 	initCause(cause);
	// }

}


