package com.supportdesk.ticket.tickets.web;

class InvalidSortException extends RuntimeException {

    InvalidSortException(String property) {
        super("Cannot sort by '" + property + "'");
    }
}