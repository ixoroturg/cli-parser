package ixoroturg.cli;

public class ReflectionException extends CliParserException {


	public ReflectionException(String message){
		super(message);
	}
	public ReflectionException(String message, Throwable cause){
		super(message);
		initCause(cause);
	}
	public static final String defaultMessage = "Reflection exception, see cause";
	public ReflectionException(Throwable cause){
		this(defaultMessage, cause);
	}
}
