package com.clt.restlayer.controller;


import com.clt.backend.crawler.CrawlerThreadManager;
import com.clt.backend.crawler.HibernateDataInjector;
import com.clt.restlayer.model.InformationLink;
import com.clt.restlayer.dao.InformationLink_Repository;
import com.clt.restlayer.dao.ErrorLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller    // This means that this class is a Controller
@RequestMapping(path="/admin") // This means URL's start with /admin (after Application path)
public class MainController {

	@Autowired
    private InformationLink_Repository InfoLinkRespository;

	@Autowired
	private ErrorLogRepository errorLogRepository;

	@GetMapping(path="/crawler")
	public String listAllThreads(Model model) {
		CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
		model.addAttribute("crawlerthreads", ctm.processTable());
		return "listThreads";
	}

	@GetMapping(path="/omar")
	public @ResponseBody
    Iterable<InformationLink> OmarsPapers() {
        return InfoLinkRespository.OmarsPapers();
	}


	/**
	 * startCrawler with path or URL
	 *
	 * sample usage with arguments:
	 * http://localhost:8080/admin/startCrawlerUpload?mode=3&option=0&path=filename.xls
	 *
	 * This would start the crawler to load the links and data of the specified excel
	 * file into the crawler database.
	 *
	 * @param Mode
	 * @param Option
	 * @param Path
	 * @return String denoting success or failure of crawler start
	 */
	@GetMapping(path="/startCrawlerUpload")
	public @ResponseBody
    String startCrawlerUpload(@RequestParam("mode") String Mode,
							  @RequestParam("option") String Option,
						      @RequestParam("path") String Path,
							  Model model)
	{

		int mode = Integer.parseInt(Mode);
	    int option = Integer.parseInt(Option);

		CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();

		HibernateDataInjector dataInjector = new HibernateDataInjector(InfoLinkRespository, errorLogRepository);

		model.addAttribute("crawlerthreads", ctm.processTable());
		model.addAttribute("crawlerMessage", ctm.addThread(mode, option, Path, dataInjector));

		return "listThreads";
	}



	/**
	 * startCrawler without path or URL
	 *
	 * sample usage with arguments:
	 * http://localhost:8080/admin/startCrawler?mode=1&option=3
	 *
	 * This would start the crawler in high-yield crawl mode.  In this mode it searches
	 *   the database for unexplored links from  sites which have yielded CLT related links
	 *   that contained 20 or more clt keywords.
	 *
	 *  http://localhost:8080/admin/startCrawler?mode=X&option=Y&path="upload_me.xls"
	 *
	 * @param Mode
	 * @param Option
	 * @return String denoting success or failure of crawler start
	 */
	@GetMapping(path="/startCrawler")
	public String startCrawler(@RequestParam("mode") String Mode,
						       @RequestParam("option") String Option,
							   Model model)
	{

		int mode = Integer.parseInt(Mode);
	    int option = Integer.parseInt(Option);

		CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
		HibernateDataInjector dataInjector = new HibernateDataInjector(InfoLinkRespository, errorLogRepository);

		model.addAttribute("crawlerthreads", ctm.processTable());
		model.addAttribute("crawlerMessage", ctm.addThread(mode, option, " ", dataInjector));

		return "listThreads";
	}


	@GetMapping(path="/getCrawlerCount")
	public @ResponseBody
	String getCrawlerCount() {

		CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();

		int cnt = ctm.getCrawlerCount();
		if (cnt==0)
			return "<h3>There are no crawlers currently running!</h3>";
		return ("<h3>Number of crawlers currently running: "+cnt+"</h3>");
	}

	@GetMapping(value="/stopCrawler")
	public String stopCrawler(@RequestParam("thread") String tid, Model model) {
		int threadID = Integer.parseInt(tid);
		String message;

		CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
		if (ctm.isActive(threadID)) {
			ctm.stopThread(threadID);
			message = "Thread "+threadID+" successfully stopped.";
		}else{
			message = "Specified thread "+tid+" is not currently running!";
		}

		model.addAttribute("crawlerthreads", ctm.processTable());
		model.addAttribute("crawlerMessage", message);
		return "listThreads";

	} // stopCrawler

	@GetMapping(value="/getProcessLog")
	public @ResponseBody
	String  getProcessLog(@RequestParam("thread") String tid) {
		try {
			int threadID = Integer.parseInt(tid);

			CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
			if (ctm.isActive(threadID)) {
				return ctm.getThreadProcessLog(threadID);
			}
			return "<h3>Process Log not available! Specified thread "+tid+" is not currently running!</h3>";
		} catch (Exception E) {
			return "<h3>ERROR: Malformed process log request!</h3>";
		}

	} // getProcessLog

	@GetMapping(value="/getErrorLog")
	public @ResponseBody
	String  getErrorLog(@RequestParam("thread") String tid) {
		int threadID = Integer.parseInt(tid);

		CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
		if (ctm.isActive(threadID)) {
			return ctm.getThreadErrorLog(threadID);
		}

		return "<h3>Runtime Error Log not available! Specified thread "+tid+" is not currently running!</h3>";
	} // getErrorLog



	/**
	 * Returns the last page (1K) of the processing log of the specified crawler
	 * @param tid
	 * @return
	 */
	@GetMapping(value="/getProcessLogTail")
	public @ResponseBody
	String  getProcessLogTail(@RequestParam("thread") String tid) {
		int threadID = Integer.parseInt(tid);

		CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
		if (ctm.isActive(threadID)) {
			return ctm.getThreadProcessLogTail(threadID);
		}

		return "<h3>Process Log not available! Specified thread "+tid+" is not currently running!</h3>";
	} // getProcessLog

	// localhost:8080/admin/argTest?arg1=aaa&arg2=bbb
	@GetMapping(value="/argTest")
	public @ResponseBody
	String stopCrawler(@RequestParam("arg1") String tid, @RequestParam("arg2") String a2) {
		return "<h3> 1:"+tid+"<br>2:"+a2+"</h3>";
	}


	@GetMapping(path="/all")
	public @ResponseBody
    Iterable<InformationLink> AllPapers(Pageable pageable) {
		return InfoLinkRespository.AllPapers(pageable);
	}

	@GetMapping(path="/home")
	public String greeting(@RequestParam(name="name", required=false, defaultValue="World") String name, Model model, Pageable pageable) {
		model.addAttribute("name", name);
		model.addAttribute("links", InfoLinkRespository.AllPapers(pageable).getContent() );
		return "home";
	}


	// http://localhost:8080/rest/informationlink?page=0&size=20

}