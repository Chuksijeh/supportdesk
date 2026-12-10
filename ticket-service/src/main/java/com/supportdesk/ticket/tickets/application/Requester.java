package com.supportdesk.ticket.tickets.application;

import java.util.UUID;

/** Who is calling: an id and whether they are support staff (agent or admin). */
public record Requester(UUID id, boolean staff) {}