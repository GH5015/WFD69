package io.github.some_example_name.model;

import java.io.Serializable;
import java.util.Date;

/** Mensagem persistente da carreira; o identificador evita avisos duplicados. */
public final class InboxMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final Date date;
    private final String category;
    private final String title;
    private final String body;
    private final String action;
    private final String playerId;
    private boolean read;

    public InboxMessage(String id, Date date, String category, String title,
                        String body, String action, String playerId) {
        this.id = id;
        this.date = date == null ? null : new Date(date.getTime());
        this.category = category;
        this.title = title;
        this.body = body;
        this.action = action;
        this.playerId = playerId;
    }

    public String getId() { return id; }
    public Date getDate() { return date == null ? null : new Date(date.getTime()); }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getAction() { return action; }
    public String getPlayerId() { return playerId; }
    public boolean isRead() { return read; }
    public void markRead() { read = true; }
}
