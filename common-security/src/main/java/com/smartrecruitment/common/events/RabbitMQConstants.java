package com.smartrecruitment.common.events;

public final class RabbitMQConstants {

    private RabbitMQConstants() {}

    public static final String EXCHANGE_NAME = "recruitment.events.exchange";

    public static final String APPLICATION_SUBMITTED_QUEUE = "application.submitted.queue";
    public static final String APPLICATION_STATUS_QUEUE = "application.status.queue";
    public static final String INTERVIEW_SCHEDULED_QUEUE = "interview.scheduled.queue";
    public static final String INTERVIEW_REMINDER_QUEUE = "interview.reminder.queue";

    public static final String APPLICATION_SUBMITTED_KEY = "application.submitted";
    public static final String APPLICATION_STATUS_KEY = "application.status.changed";
    public static final String INTERVIEW_SCHEDULED_KEY = "interview.scheduled";
    public static final String INTERVIEW_REMINDER_KEY = "interview.reminder";
}
