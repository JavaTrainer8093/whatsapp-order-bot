package com.mail.send.whatsapporderbot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mail.send.whatsapporderbot.order.Order;
import com.mail.send.whatsapporderbot.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class MessageServiceTest {

    @Test
    void tableSelectionShowsMenuAndDoesNotSave() {
        OrderRepository repo = Mockito.mock(OrderRepository.class);
        TableSessionService sessions = new TableSessionService();
        MessageService service = new MessageService(repo, sessions);

        String response = service.processMessage("919999999999@c.us", "table 3");

        assertThat(response).contains("Table 3 selected.");
        assertThat(response).contains("Menu:");
        verify(repo, never()).save(any());
    }

    @Test
    void itemSelectionAsksForConfirmation() {
        OrderRepository repo = Mockito.mock(OrderRepository.class);
        TableSessionService sessions = new TableSessionService();
        MessageService service = new MessageService(repo, sessions);

        String response1 = service.processMessage("919999999999@c.us", "1");
        assertThat(response1).contains("Reply 'yes' to confirm");
        verify(repo, never()).save(any());
    }

    @Test
    void itemThenYesThenTableSavesOrder() {
        OrderRepository repo = Mockito.mock(OrderRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        TableSessionService sessions = new TableSessionService();
        MessageService service = new MessageService(repo, sessions);

        service.processMessage("919999999999@c.us", "3");
        String responseYes = service.processMessage("919999999999@c.us", "yes");
        assertThat(responseYes).contains("Now send your table number");

        String responseTable = service.processMessage("919999999999@c.us", "t2");
        assertThat(responseTable).contains("Table 2");
        assertThat(responseTable).contains("Fried Rice");

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().getTableNumber()).isEqualTo(2);
        assertThat(captor.getValue().getItemName()).isEqualTo("Fried Rice");
    }

    @Test
    void itemThenNoCancelsAndDoesNotSave() {
        OrderRepository repo = Mockito.mock(OrderRepository.class);
        TableSessionService sessions = new TableSessionService();
        MessageService service = new MessageService(repo, sessions);

        service.processMessage("919999999999@c.us", "2");
        String response = service.processMessage("919999999999@c.us", "no");

        assertThat(response).contains("Cancelled");
        verify(repo, never()).save(any());
    }

    @Test
    void tableThenItemThenYesSavesUsingKnownTable() {
        OrderRepository repo = Mockito.mock(OrderRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        TableSessionService sessions = new TableSessionService();
        MessageService service = new MessageService(repo, sessions);

        service.processMessage("919999999999@c.us", "table 5");
        service.processMessage("919999999999@c.us", "2");
        String response = service.processMessage("919999999999@c.us", "yes");

        assertThat(response).contains("Table 5");
        assertThat(response).contains("Veg Biryani");

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(repo).save(captor.capture());
        Order saved = captor.getValue();
        assertThat(saved.getTableNumber()).isEqualTo(5);
        assertThat(saved.getItemName()).isEqualTo("Veg Biryani");
    }

    @Test
    void tableAndSelectionInOneMessageRequiresConfirmation() {
        OrderRepository repo = Mockito.mock(OrderRepository.class);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TableSessionService sessions = new TableSessionService();
        MessageService service = new MessageService(repo, sessions);

        String response1 = service.processMessage("919999999999@c.us", "table 7 3");
        assertThat(response1).contains("Reply 'yes' to confirm");
        verify(repo, never()).save(any());

        String response2 = service.processMessage("919999999999@c.us", "yes");
        assertThat(response2).contains("Table 7");
        assertThat(response2).contains("Fried Rice");

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().getTableNumber()).isEqualTo(7);
    }
}
