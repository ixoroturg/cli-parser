package ixoroturg.cli;

public class LimitException extends CliParserException {

	public long value;
	public double dbalue;
	public long min, max;
	private LimitException(String message){
		super(message);
	}

	public LimitException(String message, long value, long min, long max){
		super(message);
		this.value = value;
		this.min = min;
		this.max = max;
	}
	public LimitException(long value, long min, long max){
		super(defaultMessage);
		this.value = value;
		this.min = min;
		this.max = max;
	}

	public static final String defaultMessage = "Argument value is out of limits";
}

