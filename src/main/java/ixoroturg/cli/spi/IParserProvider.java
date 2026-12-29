package ixoroturg.cli.spi;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

import java.io.IOException;

import ixoroturg.cli.annotation.*;
import ixoroturg.util.Pointer;
import ixoroturg.cli.*;

public class IParserProvider implements ParserProvider {

	@Override
	public String getVersion() {
		return "1.0.0";
	}

	@Override
	public String[] getAuthors() {
		return new String[]{"ixoroturg"};
	}

	@Override
	public <T> T parse(Class<T> clazz, String... args) throws PositionException, LimitException, NotAllowedException, GroupNotAllowedException, ReflectionException, ProcessException, CliParserException, RequiredException, Exception {
		Context<T> ctx = new Context<T>(clazz, args);
		for(String arg: ctx){
			if("--version".equals(arg)){
				System.out.println(ctx.version);
				System.exit(0);
			} else if ("--help".equals(arg)) {
				printFullHelp(ctx);
			} else if("--".equals(arg)){
				// processAfterSlash(ctx);
				String[] last = Arrays.copyOfRange(ctx.args, ctx.pointer+1, ctx.args.length);
				ctx.remainder = last;
			} else if (arg.startsWith("--")){
				String name = arg.substring(2);
				ctx.elem = ctx.longName.get(name);
				processArgument(ctx);
			} else if(arg.startsWith("-")){
				processMultipleKeys(ctx);
			} else {
				ctx.nextPositioned();
				processArgument(ctx);
			}
		}
		// for(int i = 0; i < args.length; i++){
		// 	ctx.arg = 
		// }
		processDone(ctx);
		return (T)ctx.instance;
	}

	<T> void printUsage(Context<T> ctx){
		String usage = null;
		if(ctx.clazz.isAnnotationPresent(Usage.class)){
			usage = ctx.clazz.getAnnotation(Usage.class).value();
		} else {
			String cmd = ctx.clazz.getSimpleName();
			if(ctx.clazz.isAnnotationPresent(CommandName.class)){
				cmd = ctx.clazz.getAnnotation(CommandName.class).value();
			}
			if(ctx.sections.size() > 0 || ctx.noSectoins.size() > 0){
				cmd += " [options]";
			}
			if(ctx.positioned != null){
				String[] pos = new String[ctx.positioned.length];
				for(int i = 0; i < pos.length; i++){
					String name = null;
					if(ctx.positioned[i].isAnnotationPresent(Position.class)){
						String[] n = ctx.positioned[i].getAnnotation(Position.class).name();
						if(n.length > 0){
							name = n[0];
						}
					}
					if(name == null){
						name = ((Member) ctx.positioned[i]).getName();
					}
					pos[i] = name;
				}
				cmd +=" "+String.join(", ",pos);
			}
			if(ctx.NoPosArgument != null){
				
				cmd +=" " + getArgName(ctx.NoPosArgument) + " ";
			}
			if(ctx.remainderArgument != null){
				cmd += " -- " + getArgName(ctx.remainderArgument);
			}
			usage = cmd;
		}
		System.out.println("[Usage]\n\t"+usage+"\n");
	}

	<T> void printDescription(Context<T> ctx){
		String description = null;
		if(ctx.clazz.isAnnotationPresent(Description.class)){
			description = ctx.clazz.getAnnotation(Description.class).value();
		}
		if(description != null){
			System.out.println(description+"\n");
		}
	}
	<T> void printHelp(Context<T> ctx){
		System.out.println(ctx.version+"\n");
		printDescription(ctx);
		printUsage(ctx);
		if(ctx.elem == null){
			printFullHelp(ctx);
		} else {
			String documentation = "There is no documentation for this";
			if(ctx.elem.isAnnotationPresent(Documentation.class)){
				documentation = ctx.elem.getAnnotation(Documentation.class).value();
			}
			System.out.println("\t"+getArgName(ctx.elem)+" - "+documentation);
		}
		System.exit(0);
	}

	<T> void printElementHelp(Context<T> ctx){
		String name = getArgName(ctx.elem);
		String help = "There is no help for this";
		if(ctx.elem.isAnnotationPresent(Help.class)){
			help = ctx.elem.getAnnotation(Help.class).value();
		}
		System.out.println("\t"+name+"\t"+help);
	}

	String getArgName(AnnotatedElement elem){
		String name = null;
		if(elem.isAnnotationPresent(NoPosition.class)){
			String[] n = elem.getAnnotation(NoPosition.class).value();
			if(n.length > 0){
				name = n[0];
			} else {
				name = ((Member)elem).getName();
			}
			return name;
		}
		if(elem.isAnnotationPresent(Remainder.class)){
			String[] n = elem.getAnnotation(Remainder.class).value();
			if(n.length > 0){
				name = n[0];
			} else {
				name = ((Member)elem).getName();
			}
			return name;
		}
		if(elem.isAnnotationPresent(Position.class)){
			String[] n = elem.getAnnotation(Position.class).name();
			if(n.length > 0){
				name = n[0];
			} else {
				name = ((Member)elem).getName();
			}
			return name;
		}
		char sn = (char)-1;
		String ln = null;
		if(elem.isAnnotationPresent(ShortName.class)){
			sn = elem.getAnnotation(ShortName.class).value();
		}
		if(elem.isAnnotationPresent(LongName.class)){
			ln = elem.getAnnotation(LongName.class).value();
		}
		name = String.join(", ", new String[]{"-"+sn,"--"+ln});
		return name;
	}

	<T> void printFullHelp(Context<T> ctx){
		Comparator<AnnotatedElement> comp = (e1,e2)->{
				int i1 = -1;
				int i2 = -1;
				if(e1.isAnnotationPresent(Help.class)){
					i1 = e1.getAnnotation(Help.class).order();
				}
				if(e2.isAnnotationPresent(Help.class)){
					i2 = e2.getAnnotation(Help.class).order();
				}
				return i1 - i2;
			};
		// if(ctx.sections.size() > 0 || ctx.noSectoins.size() > 0 || ctx.positioned != null || ctx.NoPosArguments != null || ctx.remainderArgument != null){
		// 	System.out.println("Where:");
		// }
		if(ctx.sections.size() > 0){
			ctx.sections.forEach((s,list) -> {
				System.out.println("\n"+s.value()+":");
				list.sort(comp);
				list.forEach(e -> {
					ctx.elem = e;
					printElementHelp(ctx);
				});
			});
		}
		
		System.out.println("\nMisc:");
		if(ctx.noSectoins.size() > 0){
			ctx.noSectoins.sort(comp);
			ctx.noSectoins.forEach(e -> {
				ctx.elem = e;
				printElementHelp(ctx);
			});
		}

		if(ctx.positioned != null){
			System.out.println("\nPosition arguments:");
			for(int i = 0; i < ctx.positioned.length; i++){
				Member mem = (Member)ctx.positioned[i];
				System.out.print("\t"+(i+1)+": "+mem.getName()+"\t");
				// String name = getArgName(ctx.elem);
				String help = "There is no help for this";
				if(ctx.elem.isAnnotationPresent(Help.class)){
					help = ctx.elem.getAnnotation(Help.class).value();
				}
				System.out.println(help);
			}
		}

		if(ctx.NoPosArgument != null){
			System.out.println("\nOther arguments:");
			ctx.elem = ctx.NoPosArgument;
			printElementHelp(ctx);
		}
		
		if(ctx.remainderArgument != null){
			System.out.println("\nArguments after \"--\":");
			ctx.elem = ctx.remainderArgument;
			printElementHelp(ctx);
		}
	}
	
	<T> void processDone(Context<T> ctx) throws LimitException, NotAllowedException, GroupNotAllowedException, ReflectionException, ProcessException, CliParserException, RequiredException, Exception {
		if(ctx.noPosElem != null){
			ctx.elem = ctx.noPosElem;
			ctx.processNoPos = true;
			// Handlers.map.get(getType(ctx.elem)).handle(ctx);
			processArgument(ctx);
		}
		if(ctx.remainderElem != null){
			ctx.elem = ctx.remainderElem;
			ctx.processRemainder = true;
			// Handlers.map.get(getType(ctx.elem)).handle(ctx);
			processArgument(ctx);
		}

		for(AnnotatedElement e: ctx.toProcess){
			String env = null;
			if(e.isAnnotationPresent(Environment.class)){
				env = e.getAnnotation(Environment.class).value();
			}
			if(env != null){
				env = System.getenv(env);
				if(env != null){
					ctx.arg = env;
					ctx.elem = e;
					processArgument(ctx);
				}
			}
		};

		if(ctx.required.size() > 0){
			String message = getArgName(ctx.elem)+" should be specified";
			ctx.elem = ctx.required.get(0);
			if(ctx.elem.isAnnotationPresent(ErrorMessage.class)){
				message = ctx.elem.getAnnotation(ErrorMessage.class).value();
			}
			if(ctx.elem.isAnnotationPresent(ExitCode.class)){
				System.err.println(message);
				System.exit(ctx.elem.getAnnotation(ExitCode.class).value());
			}
			throw new RequiredException(message);
		}
		
		if(ctx.after != null){
			ctx.after.invoke(ctx.instance);
		}
	}
	
	<T> void processMultipleKeys(Context<T> ctx) throws LimitException, NotAllowedException, GroupNotAllowedException, ReflectionException, ProcessException, CliParserException, Exception {
		ctx.startMultipleKeys();
		while(ctx.hasNextMultipleKey()){
			char ch = ctx.getNextMultipleKey();
			// String arg = ctx.next();
			AnnotatedElement elem = ctx.shortName.get(ch);
			ctx.elem = elem;
			processArgument(ctx);
		}
	}
	
	Class<?> getType(AnnotatedElement elem){
		Class<?> type = null;
		if(elem instanceof Field f){
			type = f.getType();
		} else if(elem instanceof Method m){
			type = m.getParameters()[0].getType();
		}
		return type;
	}

	<T> void processArgument(Context<T> ctx) throws LimitException, NotAllowedException, GroupNotAllowedException, ReflectionException, ProcessException, CliParserException, Exception {
		if(ctx.noPos){
			ctx.noPos = false;
			return;
		}
		try{
			if(ctx.elem.isAnnotationPresent(OneOf.class)){
				String group = ctx.elem.getAnnotation(OneOf.class).value();
				if(ctx.group.containsKey(group)){
					AnnotatedElement elem2 = ctx.group.get(group);
					String name1 = getArgName(elem2);
					String name2 = getArgName(ctx.elem);
					throw new GroupNotAllowedException(name1+" and "+name2+" cannot be specified together");
				}
			}
			// if(ctx.elem.isAnnotationPresent(Allow.class)){
			// 	// if(ctx.allowed.get(ctx.elem).contains())
			// }
			Class<?> type = getType(ctx.elem);
			// System.out.println("type: "+type);
			// System.out.println(Handlers.map);
			Handlers.map.get(type).handle(ctx);

			ctx.required.remove(ctx.elem);
			ctx.toProcess.remove(ctx.elem);
		}catch(NotAllowedException | ProcessException | ReflectionException | LimitException | GroupNotAllowedException e){
			if(ctx.elem.isAnnotationPresent(ErrorMessage.class)){
				String message = ctx.elem.getAnnotation(ErrorMessage.class).value();
				if(ctx.elem.isAnnotationPresent(ExitCode.class)){
					System.err.println(message);
					System.exit(ctx.elem.getAnnotation(ExitCode.class).value());
				}
				e.setMessage(message);
			}
			throw e;
		}catch(CliParserException e){
			if(ctx.elem.isAnnotationPresent(ErrorMessage.class)){
				String message = ctx.elem.getAnnotation(ErrorMessage.class).value();
				if(ctx.elem.isAnnotationPresent(ExitCode.class)){
					System.err.println(message);
					System.exit(ctx.elem.getAnnotation(ExitCode.class).value());
				}
				((CliParserException) e).setMessage(message);
			}
			throw e;
		}catch(Exception e){
			if(!ctx.clazz.isAnnotationPresent(WrapException.class)){
				throw e;
			}
			CliParserException e2 = new CliParserException("Unknown exception, see cause");
			if(ctx.elem.isAnnotationPresent(ErrorMessage.class)){
				String message = ctx.elem.getAnnotation(ErrorMessage.class).value();
				if(ctx.elem.isAnnotationPresent(ExitCode.class)){
					System.err.println(message);
					System.exit(ctx.elem.getAnnotation(ExitCode.class).value());
				}
				((CliParserException) e2).setMessage(message);
			}
			e2.initCause(e);
			throw e2;
		}
	}
	
	// <T> void processAfterSlash(Context<T> ctx){
	// 	String[] last = Arrays.copyOfRange(ctx.args, ctx.pointer+1, ctx.args.length);
	// }
	
	static class Context<T> implements Iterable<String>, Iterator<String>{
		T instance;
		Class<T> clazz;
		String[] args;
		String arg;
		int pointer = 0;
		String multipleKeys;
		int multipleKeysPos = 0;
		// Map<String, >
		Map<Character, AnnotatedElement> shortName = new HashMap<>();
		Map<String, AnnotatedElement> longName = new HashMap<>();
		Map<AnnotatedElement, Set<String>> allowed = new HashMap<>();
		AnnotatedElement[] positioned = null;
		int posPointer = 0;
		AnnotatedElement elem = null;
		Object parsedObject;
		String[] splitted;
		Map<String, AnnotatedElement> group = new HashMap<>();
		boolean noPos = false;
		List<String> noPosList = new LinkedList<>();
		String[] remainder = null;
		boolean processNoPos = false;
		boolean processRemainder = false;
		AnnotatedElement remainderElem = null, noPosElem = null;
		Method after = null;
		String version = null;
		SortedMap<Section,List<AnnotatedElement>> sections = new TreeMap<>((s1,s2)->{
			return s1.order() - s2.order();
		});
		List<AnnotatedElement> noSectoins = new ArrayList<>();
		AnnotatedElement NoPosArgument = null, remainderArgument = null;

		List<AnnotatedElement> required = new ArrayList<>();
		Set<AnnotatedElement> toProcess = new HashSet<>();

		@SuppressWarnings("unchecked")
		Context(Class<T> clazz, String[] args) throws ReflectionException, PositionException{
			try {
				instance = (T)clazz.getDeclaredConstructors()[0].newInstance();
				this.clazz = clazz;
				this.args = args;
				AnnotatedElement[] fields = (AnnotatedElement[]) clazz.getDeclaredFields();
				AnnotatedElement[] methods = (AnnotatedElement[]) clazz.getDeclaredMethods();
				int p = 0;
				for(int i = 0; i < fields.length + methods.length; i++){
					AnnotatedElement elem = i < fields.length ? (AnnotatedElement)fields[i] : (AnnotatedElement)methods[i];
					if(elem.isAnnotationPresent(Remainder.class)){
						remainderElem = elem;
					}
					if(elem.isAnnotationPresent(NoPosition.class)){
						noPosElem = elem;
					}
					if(elem.isAnnotationPresent(BeforeParse.class)){
						((Method) elem).invoke(instance);
					}
					if(elem.isAnnotationPresent(AfterParse.class)){
						after = (Method)elem;
					}
					if(elem.isAnnotationPresent(Version.class)){
						if(elem instanceof Field f){
							version = (String)f.get(instance);
						} else if (elem instanceof Method m){
							version = (String)m.invoke(instance);
						}
					}
					if(elem.isAnnotationPresent(Position.class)){
						p++;
					}
					Section section = null;
					if(elem.isAnnotationPresent(ShortName.class)){
						ShortName sn = elem.getAnnotation(ShortName.class);
						shortName.put(sn.value(), elem);
						if(elem.isAnnotationPresent(Section.class)){
							section = elem.getAnnotation(Section.class);
						}
					}
					if(elem.isAnnotationPresent(LongName.class)){
						LongName ln = elem.getAnnotation(LongName.class);
						longName.put(ln.value(), elem);
						if(elem.isAnnotationPresent(Section.class)){
							section = elem.getAnnotation(Section.class);
						}
					}
					if(section == null){
						noSectoins.add(elem);
					} else {
						List<AnnotatedElement> list = sections.get(section);
						if(list == null){
							list = new ArrayList<>();
							sections.put(section,list);
						}
						list.add(elem);
					}
					if(elem.isAnnotationPresent(Allow.class)){
						Allow allow = elem.getAnnotation(Allow.class);
						allowed.put(elem, Set.of(allow.value()));
					}

					if(elem.isAnnotationPresent(NoPosition.class)){
						NoPosArgument = elem;
					}
					if(elem.isAnnotationPresent(Remainder.class)){
						remainderArgument = elem;
					}

					if(elem.isAnnotationPresent(Required.class)){
						required.add(elem);
					}
					toProcess.add(elem);
				}
				// System.out.println("Нужны: "+required);
				if(p == 0){
					return;
				}
				positioned = new AnnotatedElement[p];
				for(int i = 0; i < fields.length + methods.length; i++){
					AnnotatedElement elem = i < fields.length ? (AnnotatedElement)fields[i] : (AnnotatedElement)methods[i];
					if(!elem.isAnnotationPresent(Position.class)){
						continue;
					}
					Position position = elem.getAnnotation(Position.class);
					int pos = position.value();
					if(pos < 0){
						throw new PositionException("Position cannot be negative");
					} else if (pos > positioned.length){
						throw new PositionException("Position cannot be greater than total amount of position arguments minus one");
					}
					positioned[pos] = elem;
				}
			} catch (InstantiationException | IllegalAccessException | IllegalArgumentException
					| InvocationTargetException e) {
				throw new ReflectionException(e);
			}
		}

		String[] split() throws ReflectionException{
			if(processNoPos){
				processNoPos = false;
				return noPosList.toArray(String[]::new);
			}
			if(processRemainder){
				processRemainder = false;
				return remainder;
			}
			if(!elem.isAnnotationPresent(Delimeter.class)){
				throw new ReflectionException("Array or Collection options must have "+Delimeter.class.getName()+" annotation");
			}
			String delimeter = elem.getAnnotation(Delimeter.class).value();
			splitted = arg.split(delimeter);
			return splitted;
		}

		void startMultipleKeys(){
			// multipleKeys = args[pointer++];
			multipleKeys = arg;
			//
			// for(int i = 1; i < multipleKeys.length(); i++){
			// 	char ch = multipleKeys.charAt(i);
			// 	AnnotatedElement elem = shortName.get(ch);
			// }
			//
			multipleKeysPos = 1;
		}

		AnnotatedElement nextPositioned() throws PositionException {
			if(posPointer >= positioned.length){
				noPos = true;
				noPosList.add(arg);
				// throw new PositionException("Position is out of bounds");
			}
				AnnotatedElement elem = positioned[posPointer++];
				
			this.elem = elem;
			return elem;
		}
		boolean hasNextMultipleKey(){
			return multipleKeysPos < multipleKeys.length();
		}
		char getNextMultipleKey(){
			// System.out.println("544: Получаем: "+multipleKeysPos+" из: "+multipleKeys);
			char ch = multipleKeys.charAt(multipleKeysPos++);
			return ch;
		}
		public boolean hasNext(){
			return pointer < args.length;
		}
		public String next(){
			arg = args[pointer++];
			return arg;
		}

		@Override
		public Iterator<String> iterator() {
			return this;
		}

	}
	
}
