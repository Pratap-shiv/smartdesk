package com.smartdesk.ticket.interceptor;

import java.net.URI;
import java.time.Duration;
import java.util.Collections;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

	public static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);
	public static final int MAX_REQUEST = 5;
	public static final Duration WINDOW = Duration.ofSeconds(60);
	private static final String RATE_LIMIT_SCRIPT = """
			local current = redis.call('INCR', KEYS[1])

			if current == 1 or redis.call('TTL', KEYS[1]) == -1 then
			    redis.call('EXPIRE', KEYS[1], ARGV[1])
			end

			return current
			""";

	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	public RateLimitInterceptor(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
		this.redisTemplate = redisTemplate;
		this.objectMapper = objectMapper;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {

		if (!HttpMethod.POST.matches(request.getMethod())) {
			return true;
		}

		String clientIp = request.getRemoteAddr();

		String key = "rate_limit:create_ticket:" + clientIp;

		try {
			if (WINDOW.toSeconds() <= 0) {
				throw new IllegalArgumentException("Rate limit window must be positive");
			}

			DefaultRedisScript<Long> script = new DefaultRedisScript<>();
			script.setScriptText(RATE_LIMIT_SCRIPT);
			script.setResultType(Long.class);

			Long count = redisTemplate.execute(script, Collections.singletonList(key),String.valueOf(WINDOW.toSeconds()));

			if (count != null && count > MAX_REQUEST) {

				Long ttl = redisTemplate.getExpire(key);

				long retryAfter = (ttl != null && ttl > 0) ? ttl : WINDOW.toSeconds();

				response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
				response.setHeader("Retry-After", String.valueOf(retryAfter));
				response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);

				ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
						"Rate limit exceeded. Try again in " + retryAfter + " seconds.");

				problem.setTitle("Too Many Requests");
				problem.setInstance(URI.create(request.getRequestURI()));

				response.getWriter().write(objectMapper.writeValueAsString(problem));

				return false;
			}

		} catch (Exception ex) {
			log.warn("Redis rate limit check failed for IP '{}', allowing request: {}", clientIp, ex.getMessage());
		}

		return true;
	}

}
