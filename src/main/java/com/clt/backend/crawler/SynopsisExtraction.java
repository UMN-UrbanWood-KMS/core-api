package com.clt.backend.crawler;

/**
 * SynopsisExtraction
 *
 * Based upon source code from Karim Oumghar
 *       https://github.com/karimo94/Text-Summarizer
 */

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.regex.Pattern;

public class SynopsisExtraction {
    CrawlerControl control;
    StatusMonitor monitor;
    String mainURL;

    public SynopsisExtraction() {
        this.control = null;
        this.mainURL = null;
    }

    public SynopsisExtraction(CrawlerControl control, crawlerURL url) {
        this.control = control;
        this.monitor = control.getMonitor();
        this.mainURL = url.getMainURL();
    }

    private Map<String, Integer> getWordCounts(String text)
    {
        Map<String,Integer> allWords = new HashMap<String, Integer>();

        /* start with raw frequencies
         * scan entire text and record all words and word counts
         * so if a word appears multiple times, increment the word count for that particular word
         * if a word appears only once, add the new word to the Map
         */
        text.trim();

        String[] words = text.split("\\s+");//split with white space delimiters

        for(int i = 0; i < words.length; i++)
        {

            if(allWords.containsKey(words[i]))//do a check to see if a word already exists in the collection
            {
                allWords.put(words[i], allWords.get(words[i]) + 2);
            }
            else
            {
                allWords.put(words[i], 1);
            }
        }
        return allWords;
    }


    private Map<String,Integer> filterStopWords(Map<String, Integer> d)
    {
        //filter any stop words here, so remove from the dictionary collection
        //return a dictionary, use the dictionary to store the frequency of a word and the word itself
        String[] stop_words = { "a","able","about","after","all","also","am",
                "an","and","any","are","as","at","be","been","but","by","can","cannot","could","did",
                "do","does","either","else","ever","every","for","from","get","got","had","has","have","he","her","hers","him","his","how","I",
                "if","in","into","is","it","its","just","let","like","likely","may","me",
                "might","most","must","my","neither","no","not","of","off",
                "often","on","only","or","other","our","own","said","say","says","she",
                "should","so","some","than","that","the","their","them","then","there",
                "these","they","this","they're","to","too","that's","us","was","we","were",
                "what","when","where","which","while","who","whom","why","will","with",
                "would","yet","you","your", "you're" };

        for(int i= 0; i < stop_words.length; i++)
        {
            if(d.containsKey(stop_words[i]))
            {
                d.remove(stop_words[i]);
            }
        }

        return d;
    }

    private String[] getSentences(String text)
    {
        text = text.replace("Mr.", "Mr").replace("Ms.", "Ms").replace("Dr.", "Dr").replace("Jan.", "Jan").replace("Feb.", "Feb")
                .replace("Mar.", "Mar").replace("Apr.", "Apr").replace("Jun.", "Jun").replace("Jul.", "Jul").replace("Aug.", "Aug")
                .replace("Sep.","Sep").replace("Sept.", "Sept").replace("Oct.", "Oct").replace("Nov.", "Nov").replace("Dec.", "Dec")
                .replace("St.", "St").replace("Prof.", "Prof").replace("Mrs.", "Mrs").replace("Gen.", "Gen")
                .replace("Corp.", "Corp").replace("Mrs.", "Mrs").replace("Sr.","Sr").replace("Jr.", "Jr").replace("cm.", "cm")
                .replace("Ltd.", "Ltd").replace("Col.", "Col").replace("vs.", "vs").replace("Capt.", "Capt")
                .replace("Univ.", "University").replace("Sgt.", "Sgt").replace("ft.","ft").replace("in.","in")
                .replace("Ave.", "Ave").replace("Univ.", "University").replace("Lt.", "Lt").replace("etc.", "etc").replace("mm.", "mm")
                .replace("\n\n", "").replace("\n", "").replace("\r", "");

        //we need to fix alphabet letters like A. B. etc...use a regex
        text = text.replaceAll("([A-Z])\\.", "$1");

        //split using ., !, ?, and omit decimal numbers
        String pattern = "(?<!\\d)\\.(?!\\d)|(?<=\\d)\\.(?!\\d)|(?<!\\d)\\.(?=\\d)";
        Pattern pt = Pattern.compile(pattern);

        String[] sentences = pt.split(text);
        return sentences;
    }


    private String search(String[] sentences, String word)
    {
        //search for a particular sentence containing a particular word
        //this function will return the first matching sentence that has a value word
        String first_matching_sentence = null;
        for(int i = 0; i < sentences.length; i++)
        {
            if(sentences[i].contains(word))
            {
                first_matching_sentence = sentences[i];
            }
        }
        return first_matching_sentence;
    }


    private List<String> sortByFreqThenDropFreq(Map<String,Integer> wordFrequencies)
    {
        //sort the dictionary, sort by frequency and drop counts ['code', language']
        //return a List<string>
        List<String> sortedCollection = new ArrayList<String>(wordFrequencies.keySet());
        Collections.sort(sortedCollection);
        Collections.reverse(sortedCollection);	//largest to smallest
        return sortedCollection;
    }


    private String formatFirstSentence(String firstSentence, String[] sentences) {
        String datePatternString = "(Monday|Tuesday|Wednesday|Thursday|Friday|Saturday)\\s\\d{1,2}\\s(January|February|March|April|May|June|July|August|September|October|November|December)\\s\\d{4}\\s\\d{1,2}\\.\\d{2}(\\sEST|\\sPST)";

        firstSentence = firstSentence.replace("Last modified on", "");
        firstSentence = firstSentence.replaceAll(datePatternString,"");

        String bbcArticles = "Share this with Email Facebook Messenger Messenger Twitter Pinterest WhatsApp LinkedIn Copy this link These are external links and will open in a new window ";
        String guardianArticles = "We use cookies to improve your experience on our site and to show you personalised advertising";

        //account for bbc articles
        if(firstSentence.contains(bbcArticles)) {
            firstSentence = firstSentence.replace(bbcArticles, "");
            sentences[0] = firstSentence;
        }

        //handle guardian articles, get index 2 for first sentence
        if(firstSentence.contains("First published on") || firstSentence.contains(guardianArticles))
        {
            //remove
            firstSentence = firstSentence.replace("First published on", "");

            //re-order first sentence to index 2
            firstSentence = sentences[2];

        }

        return firstSentence;
    }


    public String process(String text, int maxSummarySize)
    {
        int i = 0;
        int wordCount = 0;
        int wordlength = 0;
        int whitespaceCount = 0;

		StringBuilder paragraph = new StringBuilder();
		StringBuilder sentence = new StringBuilder();
		StringBuilder word = new StringBuilder();

        while (i < text.length()) {
            char c = text.charAt(i);
            if (c > 32 && c < 127) { // valid character;
                if (wordlength == 0)
                    word = new StringBuilder();
                word.append(c);
                whitespaceCount = 0;
                wordlength++;
            } else {				// whitespace
                if (whitespaceCount == 0) {
                    // first whitespace
                    if (wordlength >= 1) {
                        // whitespace marks the end of a word.
                        sentence.append(" ");
                        sentence.append(word);
                        wordlength = 0;
                        wordCount++;
                    }
                } else if (whitespaceCount >=1) {
                    // > 1 consecutive whitespace

                    if (wordCount > 5) {  // min of 4 words needed to make a sentence
                        String tempSentence = sentence.toString();
                        tempSentence.trim(); // didn't remove beginning spaces...
                        tempSentence.startsWith(" ");
                            tempSentence = tempSentence.substring(1,tempSentence.length());
                        if (tempSentence.endsWith("."))
                            tempSentence = tempSentence.substring(0,tempSentence.length()-1);

                        //System.out.println("<<"+tempSentence+">>");

                        if (!(tempSentence.equalsIgnoreCase("Caring for the land and serving people")) &&
                            !(tempSentence.equalsIgnoreCase("A .gov website belongs to an official government organization in the United States")) &&
                            !(tempSentence.equalsIgnoreCase("An official website of the United States government")) &&
                            !(tempSentence.trim().equalsIgnoreCase("National Genomics Center for Wildlife and Fish")) &&
                            !(tempSentence.trim().equalsIgnoreCase("Wildlife and Terrestrial Ecosystems Research Centers and Groups")) &&
                            !(tempSentence.trim().equalsIgnoreCase("Rocky Mountain Research Station ")) &&
                            !(tempSentence.trim().equalsIgnoreCase("United States Department of Agriculture Search")) &
                            !(tempSentence.equalsIgnoreCase(") or https:// means you ve safely connected to the .gov website. Share sensitive information only on official, secure websites"))
                        ) { // filter out the FS slogan
                            paragraph.append(" ");
                            paragraph.append(tempSentence);
                            paragraph.append(".");
                        } // Not FS slogan or other common sentence/slogan.
                    }
                    sentence.delete(0, sentence.length());
                    wordCount = 0;
                }
                whitespaceCount++;
            }
            i++;
            //System.out.println("[["+c+"]] <"+word.toString()+"> <"+sentence.toString()+">");
        } // while

		if (wordCount > 5) {
			paragraph.append(" ");
			paragraph.append(sentence);
			//paragraph.append(". ");
		}

        text = paragraph.toString().trim();
        text = text.trim();
        text = text.replace("  ", " ");

        if (text.equals("") || text.equals(" ") || text.equals("\n")) {
            String msg = "Nothing to summarize...";
            return msg;
        }

        //start with raw freqs
        Map<String, Integer> wordFrequencies = getWordCounts(text);

        //filter
        Map<String, Integer> filtered = filterStopWords(wordFrequencies);

        //sort
        List<String> sorted = sortByFreqThenDropFreq(filtered);

        //split the sentences
        String[] sentences = getSentences(text);

        //we should have the first sentence be part of the summary
        String firstSentence = sentences[0];


        //format the first sentence to remove useless text
        firstSentence = formatFirstSentence(firstSentence, sentences);

        //after formatting, re-assign the first sentence to index 0 of the array
        //sentences[0] = firstSentence;

        //select up to maxSummarySize sentences, so create a List<String>
        List<String> setSummarySentences = new ArrayList<String>();

        //add first sentence to setSummarySentences
        setSummarySentences.add(firstSentence);

        //foreach string in the sorted list
        for (String Word : sorted) {
            String first_matching_sentence = search(sentences, Word);
            //add to summary list
            setSummarySentences.add(first_matching_sentence);
            if (setSummarySentences.size() > maxSummarySize) {
                //remove any duplicate sentences that might come up
                if(setSummarySentences.size() > maxSummarySize) {
                    setSummarySentences.remove(maxSummarySize);
                } // if
                break;
            } // if
        } //for

        //construct the summary size out of select sentences
        StringBuilder summary = new StringBuilder();

        for(String Sentence : sentences)//foreach string sentence in sentences list
        {
            if(setSummarySentences.contains(Sentence))
            {
                //produce each sentence with a bullet point and good amounts of spacing
                summary.append(Sentence +  ". ");
            }
        }

        //  s = s.replaceAll("[^a-zA-Z0-9] ,.", "");

        return summary.toString();
    } // process
} // SynopsisExtraction