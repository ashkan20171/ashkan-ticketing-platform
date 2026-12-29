package com.ashkan.ticketing.report.service;

import com.ashkan.ticketing.ticket.domain.Ticket;
import com.ashkan.ticketing.ticket.domain.TicketPriority;
import com.ashkan.ticketing.ticket.domain.TicketStatus;
import com.ashkan.ticketing.ticket.repository.TicketRepository;
import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.domain.User;
import com.ashkan.ticketing.user.repository.UserRepository;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReportExportService {
    private final TicketRepository tickets;
    private final UserRepository users;
    public ReportExportService(TicketRepository tickets, UserRepository users) { this.tickets=tickets; this.users=users; }

    @Transactional(readOnly=true)
    public byte[] excel(Instant from, Instant to, TicketStatus status, TicketPriority priority, String assigneeId, Authentication auth) {
        List<Ticket> rows=rows(from,to,status,priority,assigneeId,auth);
        try (Workbook wb=new XSSFWorkbook(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            Sheet sheet=wb.createSheet("Tickets");
            String[] headers={"Ticket ID","Title","Status","Priority","Category","Requester","Assignee","Created at","Due at"};
            Row head=sheet.createRow(0); CellStyle style=wb.createCellStyle(); Font font=wb.createFont(); font.setBold(true); style.setFont(font);
            for(int i=0;i<headers.length;i++){Cell c=head.createCell(i);c.setCellValue(headers[i]);c.setCellStyle(style);}
            int index=1;
            for(Ticket t:rows){Row row=sheet.createRow(index++);String[] values={t.getId(),t.getTitle(),t.getStatus().name(),t.getPriority().name(),t.getCategory().name(),t.getRequester().getEmail(),t.getAssignee()==null?"":t.getAssignee().getEmail(),t.getCreatedAt().toString(),t.getDueAt()==null?"":t.getDueAt().toString()};for(int i=0;i<values.length;i++)row.createCell(i).setCellValue(values[i]);}
            for(int i=0;i<headers.length;i++)sheet.autoSizeColumn(i);
            wb.write(out);return out.toByteArray();
        } catch(Exception e){throw new IllegalStateException("ساخت فایل Excel ناموفق بود.",e);}
    }

    @Transactional(readOnly=true)
    public byte[] pdf(Instant from, Instant to, TicketStatus status, TicketPriority priority, String assigneeId, Authentication auth) {
        List<Ticket> rows=rows(from,to,status,priority,assigneeId,auth);
        StringBuilder html=new StringBuilder("<html><head><meta charset='UTF-8'><style>@font-face{font-family:noto}body{font-family:noto,sans-serif;direction:rtl;font-size:10px}h1{color:#514db3}table{width:100%;border-collapse:collapse}th,td{border:1px solid #ddd;padding:6px;text-align:right}th{background:#eee}</style></head><body><h1>گزارش تیکت‌های Ashkan Ticketing</h1><p>از ").append(from).append(" تا ").append(to).append(" — تعداد: ").append(rows.size()).append("</p><table><thead><tr><th>شناسه</th><th>عنوان</th><th>وضعیت</th><th>اولویت</th><th>درخواست‌دهنده</th><th>کارشناس</th><th>تاریخ ثبت</th></tr></thead><tbody>");
        for(Ticket t:rows) html.append("<tr><td>").append(esc(t.getId())).append("</td><td>").append(esc(t.getTitle())).append("</td><td>").append(t.getStatus()).append("</td><td>").append(t.getPriority()).append("</td><td>").append(esc(t.getRequester().getEmail())).append("</td><td>").append(esc(t.getAssignee()==null?"—":t.getAssignee().getEmail())).append("</td><td>").append(t.getCreatedAt()).append("</td></tr>");
        html.append("</tbody></table></body></html>");
        try(ByteArrayOutputStream out=new ByteArrayOutputStream();InputStream font=getClass().getResourceAsStream("/fonts/NotoSansArabic-Regular.ttf")){
            if(font==null)throw new IllegalStateException("فونت گزارش PDF پیدا نشد.");
            byte[] fontBytes=font.readAllBytes();
            PdfRendererBuilder builder=new PdfRendererBuilder();builder.useFont(()->new java.io.ByteArrayInputStream(fontBytes),"noto");builder.withHtmlContent(html.toString(),null);builder.toStream(out);builder.run();return out.toByteArray();
        }catch(Exception e){throw new IllegalStateException("ساخت فایل PDF ناموفق بود.",e);}
    }

    private List<Ticket> rows(Instant from,Instant to,TicketStatus status,TicketPriority priority,String assigneeId,Authentication auth){
        if(from==null||to==null||from.isAfter(to)||ChronoUnit.DAYS.between(from,to)>366)throw new IllegalArgumentException("بازه گزارش نامعتبر است؛ حداکثر بازه ۳۶۶ روز است.");
        User actor=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        boolean staff=actor.getRole()!=Role.CUSTOMER;
        if(!staff && assigneeId!=null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return tickets.findByCreatedAtBetween(from,to).stream().filter(t->staff||t.getRequester().getId().equals(actor.getId()))
                .filter(t->status==null||t.getStatus()==status).filter(t->priority==null||t.getPriority()==priority)
                .filter(t->assigneeId==null||(t.getAssignee()!=null&&assigneeId.equals(t.getAssignee().getId()))).toList();
    }
    private String esc(String s){return s==null?"":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}
}
