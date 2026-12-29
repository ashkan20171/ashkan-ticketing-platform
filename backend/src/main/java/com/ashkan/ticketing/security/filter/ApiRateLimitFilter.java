package com.ashkan.ticketing.security.filter;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
@Component
public class ApiRateLimitFilter extends OncePerRequestFilter {
 private record Window(long startedAt,AtomicInteger count){}
 private final ConcurrentHashMap<String,Window> windows=new ConcurrentHashMap<>();
 private static final long WINDOW_MS=60_000L;
 @Override protected boolean shouldNotFilter(HttpServletRequest request){return !request.getRequestURI().startsWith("/api/");}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  long now=System.currentTimeMillis(); String ip=req.getRemoteAddr();
  boolean auth=req.getRequestURI().startsWith("/api/v1/auth/login")||req.getRequestURI().startsWith("/api/v1/auth/register")||req.getRequestURI().startsWith("/api/v1/auth/refresh");
  int limit=auth?10:120; String key=ip+":"+(auth?"AUTH":"API");
  Window w=windows.compute(key,(k,old)->old==null||now-old.startedAt()>=WINDOW_MS?new Window(now,new AtomicInteger(0)):old);
  int count=w.count().incrementAndGet();
  if(count>limit){res.setStatus(429);res.setContentType(MediaType.APPLICATION_JSON_VALUE);res.setHeader("Retry-After","60");
   res.getWriter().write("{\\"success\\":false,\\"message\\":\\"تعداد درخواست‌ها بیش از حد مجاز است. کمی بعد دوباره تلاش کنید.\\"}");return;}
  if(windows.size()>10000) windows.entrySet().removeIf(e->now-e.getValue().startedAt()>WINDOW_MS*2);
  chain.doFilter(req,res);
 }
}
