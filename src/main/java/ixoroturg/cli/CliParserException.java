package ixoroturg.cli;

public class CliParserException extends Exception {

	String message = null;
	public CliParserException(String message){
		super(message);
		this.message = message;
	}

	public void setMessage(String message){
		this.message = message;
	}
	@Override
	public String getMessage(){
		return message;
	}
}
