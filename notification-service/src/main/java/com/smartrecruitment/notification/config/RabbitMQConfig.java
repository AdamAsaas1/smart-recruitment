package com.smartrecruitment.notification.config;

import com.smartrecruitment.common.events.RabbitMQConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange recruitmentExchange() {
        return new TopicExchange(RabbitMQConstants.EXCHANGE_NAME);
    }

    @Bean
    public Queue applicationSubmittedQueue() {
        return new Queue(RabbitMQConstants.APPLICATION_SUBMITTED_QUEUE, true);
    }

    @Bean
    public Queue applicationStatusQueue() {
        return new Queue(RabbitMQConstants.APPLICATION_STATUS_QUEUE, true);
    }

    @Bean
    public Queue interviewScheduledQueue() {
        return new Queue(RabbitMQConstants.INTERVIEW_SCHEDULED_QUEUE, true);
    }

    @Bean
    public Queue interviewReminderQueue() {
        return new Queue(RabbitMQConstants.INTERVIEW_REMINDER_QUEUE, true);
    }

    @Bean
    public Binding bindApplicationSubmitted(Queue applicationSubmittedQueue, TopicExchange recruitmentExchange) {
        return BindingBuilder.bind(applicationSubmittedQueue).to(recruitmentExchange).with(RabbitMQConstants.APPLICATION_SUBMITTED_KEY);
    }

    @Bean
    public Binding bindApplicationStatus(Queue applicationStatusQueue, TopicExchange recruitmentExchange) {
        return BindingBuilder.bind(applicationStatusQueue).to(recruitmentExchange).with(RabbitMQConstants.APPLICATION_STATUS_KEY);
    }

    @Bean
    public Binding bindInterviewScheduled(Queue interviewScheduledQueue, TopicExchange recruitmentExchange) {
        return BindingBuilder.bind(interviewScheduledQueue).to(recruitmentExchange).with(RabbitMQConstants.INTERVIEW_SCHEDULED_KEY);
    }

    @Bean
    public Binding bindInterviewReminder(Queue interviewReminderQueue, TopicExchange recruitmentExchange) {
        return BindingBuilder.bind(interviewReminderQueue).to(recruitmentExchange).with(RabbitMQConstants.INTERVIEW_REMINDER_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
