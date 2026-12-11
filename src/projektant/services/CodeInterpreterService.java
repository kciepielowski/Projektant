package projektant.services;

import projektant.Globals;
import projektant.component.helpers.ComponentsInterface;

public class CodeInterpreterService {

	public static void execute(String code) {
		codeWorker(code+" ", true);
	}

	public static void validate(String code) {
		codeWorker(code+" ", false);
	}
	private static void codeWorker(String code, boolean is_execute) {
		String word = "";
		String prevWord = "";
		String subcode = "";
		ComponentsInterface activeComponent = null;
		boolean ifStatment = false;
		boolean setVisible = false;
		boolean boolResult = false;
		boolean equals = false;
		boolean greater = false;
		boolean less = false;
		boolean greaterEquals = false;
		boolean lessEquals = false;
		int codePartBracketOpen = 0;
		int booleanBracketOpen = 0;
		for (int i = 0; i < code.length(); i++){
			char c = code.charAt(i);
			if (codePartBracketOpen > 0) {
				switch (c) {
				case '{':
					++codePartBracketOpen;
					subcode = subcode + c;
					break;
				case '}':
					--codePartBracketOpen;
					break;
				default:
					subcode = subcode + c;
					break;
				}
				if (codePartBracketOpen == 0) {
					codeWorker(subcode + " ", is_execute);
					subcode = "";
				}
			} else
			{
				if (word.isEmpty() && wordStartAllowedChar(c)) {
						word = "" + c;
				} else {
					if(wordAllowedChar(c) && !word.isEmpty()) {
						word = word + c;
					} else {
						switch(c) {
						case '(':
							if(ifStatment) {
								++booleanBracketOpen;
							}
							break;
						case ')':
							/*
							 * TODO: check boolean value
							 */
							if(ifStatment) {
								ifStatment = (--booleanBracketOpen>0);
							}
							break;
						case '{':
							++codePartBracketOpen;
							subcode = "";
							break;
						case '}':
							--codePartBracketOpen;
							break;
						case '.':
							activeComponent = getComponent(word);
							break;
						case '=':
							switch (code.charAt(i+1)) {
							case '>':
								greaterEquals = true;
								i++;
								break;
							case '<':
								lessEquals = true;
								i++;
								break;
							default:
								equals = true;
								break;
							}
							break;
						case ';':
							if (booleanBracketOpen == 0 && setVisible && equals && is_execute) activeComponent.setVisible(boolResult);
							equals = false;
							greater = false;
							less = false;
							greaterEquals = false;
							lessEquals = false;
							activeComponent = null;
						    break;
						default:
							break;
						}
						System.out.println(word);
						switch(word) {
						case "if":
							ifStatment = true;
							break;
						case "visible":
							setVisible = true;
							break;
						case "true":
							boolResult = true;
							break;
						case "false":
							boolResult = false;
							break;
						default:
							break;
						}
						prevWord = word;
						word = "";
					}
				}
			}
		}
	}
	private static boolean wordAllowedChar(char c) {
		return ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || c == '_');
	}

	private static boolean wordStartAllowedChar(char c) {
		return ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z'));
	}
	private static ComponentsInterface getComponent(String name) {
		for(ComponentsInterface c: Globals.componentList){
			if (name.equals(c.getName())){
			   return c;
			}
		}
		return null;
	}
}
