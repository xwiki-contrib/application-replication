/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.replication.internal.message.question;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.contrib.replication.InvalidReplicationMessageException;
import org.xwiki.contrib.replication.ReplicationAnswer;
import org.xwiki.contrib.replication.ReplicationMessage;
import org.xwiki.contrib.replication.ReplicationMessageReader;
import org.xwiki.contrib.replication.ReplicationReceiverMessage;
import org.xwiki.contrib.replication.internal.message.ReplicationReceiverMessageEvent;
import org.xwiki.observation.ObservationManager;
import org.xwiki.test.LogLevel;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectComponentManager;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.test.mockito.MockitoComponentManager;

import ch.qos.logback.classic.Level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Validate {@link ReplicationAnswerReceiver}.
 * 
 * @version $Id$
 */
@ComponentTest
@ComponentList(ReplicationAnswerManager.class)
class ReplicationAnswerReceiverTest
{
    private static final String QUESTION_ID = "question";

    private static final String SOURCE = "source";

    @InjectMockComponents
    private ReplicationAnswerReceiver receiver;

    @MockComponent
    private ReplicationMessageReader messageReader;

    @MockComponent
    private ObservationManager observation;

    @InjectComponentManager
    private MockitoComponentManager componentManager;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private ReplicationReceiverMessage answer;

    @BeforeEach
    void beforeEach() throws InvalidReplicationMessageException
    {
        this.answer = mock(ReplicationReceiverMessage.class);
        when(this.answer.getType()).thenReturn(ReplicationMessage.TYPE_ANSWER);
        when(this.answer.getSource()).thenReturn(SOURCE);
        when(this.messageReader.getMetadata(this.answer, ReplicationMessage.METADATA_ANSWER_QUESTION_ID, true))
            .thenReturn(QUESTION_ID);
    }

    @Test
    void receiveAnswerToLocalQuestion() throws Exception
    {
        CompletableFuture<ReplicationAnswer> future =
            this.componentManager.<ReplicationAnswerManager>getInstance(ReplicationAnswerManager.class)
                .ask(QUESTION_ID, List.of(SOURCE));

        this.receiver.receive(this.answer);

        assertTrue(future.isDone());
        assertEquals(List.of(this.answer), future.get().getAnswers());
        verify(this.observation).notify(any(ReplicationReceiverMessageEvent.class), same(this.answer));
    }

    @Test
    void receiveAnswerToQuestionUnknownLocally() throws Exception
    {
        when(this.answer.getId()).thenReturn("answer");

        // The question was asked by another cluster node before this one was started
        this.receiver.receive(this.answer);

        assertEquals("Received an answer [answer] to the question with id [question] which is unknown to this cluster"
            + " node (it might have been asked by another cluster node before this one was started)",
            this.logCapture.getMessage(0));
        assertEquals(Level.WARN, this.logCapture.getLogEvent(0).getLevel());

        // The other cluster nodes are still informed of the answer
        verify(this.observation).notify(any(ReplicationReceiverMessageEvent.class), same(this.answer));
    }
}
