package com.sh.multitone.server;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.Config;

public class ApiFilter implements Filter {
	private static final Logger LOG = LoggerFactory.getLogger(ApiFilter.class.getName());
	
	@Override
	public void init(FilterConfig arg0) throws ServletException {
	}

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
		String regEx = Config.get("api.whiteList");
		if (regEx == null) {
			regEx = ".*";
		}
		if (request.getRemoteAddr().matches(regEx)) {
			chain.doFilter(request, response);
		} else {
			LOG.error("{} FILTERED by regex {}", request.getRemoteAddr(), regEx);
			((HttpServletResponse)response).sendError(HttpServletResponse.SC_FORBIDDEN);
		}
	}

	@Override
	public void destroy() {
	}
}
