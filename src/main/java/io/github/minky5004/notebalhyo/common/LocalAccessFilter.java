package io.github.minky5004.notebalhyo.common;

import java.io.IOException;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** 로그인이 없는 서버에 브라우저로 연 다른 웹사이트가 보내는 요청을 막는 입구. */
@Component
class LocalAccessFilter extends OncePerRequestFilter {

	private static final Set<String> LOCAL_NAMES = Set.of("127.0.0.1", "localhost");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		// 자기 주소를 127.0.0.1 로 연결해 같은 사이트인 척하는 공격(DNS 리바인딩)은 이름으로만 구분
		if (LOCAL_NAMES.contains(request.getServerName()) && isFromOwnPage(request)) {
			chain.doFilter(request, response);
		}
		else {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
		}
	}

	/** 두 헤더 모두 웹사이트가 바꾸지 못하는 값. 둘 다 없으면 브라우저가 아닌 프로그램. */
	private boolean isFromOwnPage(HttpServletRequest request) {
		String site = request.getHeader("Sec-Fetch-Site");
		if (site != null) {
			return site.equals("same-origin") || site.equals("none");
		}
		String origin = request.getHeader(HttpHeaders.ORIGIN);
		return origin == null || origin.equals("http://" + request.getHeader(HttpHeaders.HOST));
	}

}
