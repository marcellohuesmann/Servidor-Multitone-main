package com.sh.multitone.server.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

public class RegexWordProcessor implements WordProcessor {

	private final StringBuilder sb = new StringBuilder();
	
	private final Stack<String> parentheses = new Stack<String>();

	@Override
	public boolean processWord(final Word word) {
		if (word.getWord() == null)
			return false;
		sb.append(word.getWord());
		sb.append(word.getChildren().isEmpty() && parentheses.peek() != "]" ? "|" : "");
		return false;
	}

	@Override
	public void preChildren(final Word word) {
		// sb.setLength(sb.length() - 1); // chop off "|"

		sb.append(getOpeningParenthesis(word));
	}

	@Override
	public void postChildren(final Word word) {
		if(parentheses.peek() != "]") {
			sb.setLength(sb.length() - 1); // chop off "|"
		}
		sb.append(getClosingParenthesis());
		sb.append(word.isComplete() ? "?" : "");
		sb.append("|");
	}

	/**
	 * Checks whether a parenthesis is required around the children of this
	 * word.
	 * Append parenthesis only, if:
	 * - word has more than one child or
	 * - word has one child c and ( c has children or c.word.length > 1 )
	 * 
	 * But: A precondition for preChildren to be called is that there is at
	 * least 1 child, so:
	 * Append parenthesis only, if:
	 * - word has more than one child or
	 * - the one child c has children or c.word.length > 1
	 * 
	 * @param word
	 * @return true if children of this word should be put in parenthesis.
	 */
	private String getOpeningParenthesis(final Word word) {
		if (word.getWord() == null) {
			parentheses.push("");
			return "";
		}
		final List<Word> children = new ArrayList<Word>(word.getChildren());
		if(children.size() > 1){
			if(children.stream().allMatch(child -> child.getWord().length() == 1)){
				parentheses.push("]");
				return "[";			
			} else {
				parentheses.push(")");
				return "(?:";			
			}
		} else if(!children.get(0).getChildren().isEmpty()) {
			parentheses.push(")");
			return "(?:";			
		} else if(children.get(0).getWord().length() > 1) {
			parentheses.push(")");
			return "(?:";			
		} else {
			parentheses.push("");
			return "";			
		}
	}
	
	private String getClosingParenthesis() {
		return parentheses.pop();
	}

	public String getResult() {
		sb.setLength(sb.length() - 1); // chop off "|"
		return sb.toString();
	}
}
