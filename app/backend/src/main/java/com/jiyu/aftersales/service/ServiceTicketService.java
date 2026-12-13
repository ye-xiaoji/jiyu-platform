package com.jiyu.aftersales.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.aftersales.dto.ServiceTicketDtos;
import com.jiyu.aftersales.entity.ServiceTicketDO;
import com.jiyu.aftersales.enums.ServiceTicketStatus;
import com.jiyu.aftersales.mapper.ServiceTicketMapper;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.product.service.ProductQueryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 售后工单：用户确认 AI 诊断后创建，用户只看自己的，管理员可看全部并流转状态。 */
@Service
@RequiredArgsConstructor
public class ServiceTicketService {
    private static final int MAX_LIST = 100;

    private final ServiceTicketMapper ticketMapper;
    private final ProductQueryService productQueryService;
    private final ObjectMapper objectMapper;

    @Transactional
    public ServiceTicketDtos.TicketView create(Long userId, ServiceTicketDtos.CreateRequest request) {
        var product = productQueryService.detail(request.productId(), null);
        ServiceTicketDO ticket = new ServiceTicketDO();
        ticket.setUserId(userId);
        ticket.setProductId(product.id());
        ticket.setProductTitle(product.title());
        ticket.setSymptom(blankToEmpty(request.symptom()));
        ticket.setErrorCode(blankToEmpty(request.errorCode()));
        ticket.setSummary(request.summary().trim());
        ticket.setSources(arrayOrEmpty(request.sources()));
        ticket.setStatus(ServiceTicketStatus.OPEN);
        ticket.setAdminNote("");
        ticketMapper.insertTicket(ticket);
        return view(ticket);
    }

    public List<ServiceTicketDtos.TicketView> listMine(Long userId) {
        return ticketMapper.selectList(Wrappers.<ServiceTicketDO>lambdaQuery()
                        .eq(ServiceTicketDO::getUserId, userId)
                        .orderByDesc(ServiceTicketDO::getCreatedAt)
                        .orderByDesc(ServiceTicketDO::getId)
                        .last("LIMIT " + MAX_LIST))
                .stream().map(this::view).toList();
    }

    public ServiceTicketDtos.TicketView detailMine(Long userId, Long id) {
        ServiceTicketDO ticket = ticketMapper.selectOne(Wrappers.<ServiceTicketDO>lambdaQuery()
                .eq(ServiceTicketDO::getId, id).eq(ServiceTicketDO::getUserId, userId));
        if (ticket == null) throw new BizException(ErrorCode.SERVICE_TICKET_NOT_FOUND);
        return view(ticket);
    }

    public List<ServiceTicketDtos.TicketView> listAdmin(ServiceTicketStatus status) {
        var query = Wrappers.<ServiceTicketDO>lambdaQuery()
                .orderByDesc(ServiceTicketDO::getCreatedAt)
                .orderByDesc(ServiceTicketDO::getId)
                .last("LIMIT " + MAX_LIST);
        if (status != null) query.eq(ServiceTicketDO::getStatus, status);
        return ticketMapper.selectList(query).stream().map(this::view).toList();
    }

    @Transactional
    public ServiceTicketDtos.TicketView updateAdmin(Long id, ServiceTicketDtos.AdminUpdateRequest request) {
        ServiceTicketDO ticket = ticketMapper.selectById(id);
        if (ticket == null) throw new BizException(ErrorCode.SERVICE_TICKET_NOT_FOUND);
        ticketMapper.updateStatus(id, request.status().name(), blankToEmpty(request.adminNote()));
        return view(ticketMapper.selectById(id));
    }

    private JsonNode arrayOrEmpty(JsonNode value) {
        return value != null && value.isArray() ? value : objectMapper.createArrayNode();
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private ServiceTicketDtos.TicketView view(ServiceTicketDO ticket) {
        return new ServiceTicketDtos.TicketView(ticket.getId(), ticket.getUserId(), ticket.getProductId(),
                ticket.getProductTitle(),
                ticket.getSymptom(), ticket.getErrorCode(), ticket.getSummary(), ticket.getSources(),
                ticket.getStatus(), ticket.getAdminNote(), ticket.getCreatedAt(), ticket.getUpdatedAt());
    }
}
