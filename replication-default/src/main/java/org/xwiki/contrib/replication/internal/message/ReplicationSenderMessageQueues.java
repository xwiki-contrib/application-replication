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
package org.xwiki.contrib.replication.internal.message;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.replication.ReplicationException;
import org.xwiki.contrib.replication.ReplicationInstance;
import org.xwiki.contrib.replication.internal.message.ReplicationSenderQueueEvent.Action;
import org.xwiki.observation.ObservationManager;

/**
 * The queues of messages to send to each instance, on the current cluster node.
 * 
 * @version $Id$
 * @since 2.4.3
 */
@Component(roles = ReplicationSenderMessageQueues.class)
@Singleton
public class ReplicationSenderMessageQueues
{
    /**
     * Carry the failure to start a queue out of {@link Map#computeIfAbsent(Object, java.util.function.Function)}.
     */
    private static final class QueueStartException extends RuntimeException
    {
        private static final long serialVersionUID = 1L;

        QueueStartException(ReplicationException cause)
        {
            super(cause);
        }

        @Override
        public synchronized ReplicationException getCause()
        {
            return (ReplicationException) super.getCause();
        }
    }

    @Inject
    private Provider<ReplicationSenderMessageQueue> queueProvider;

    @Inject
    private ObservationManager observation;

    private final Map<String, ReplicationSenderMessageQueue> queues = new ConcurrentHashMap<>();

    /**
     * @param instanceURI the URI of the instance
     * @return the queue associated with the instance, or {@code null} if there is none
     */
    public ReplicationSenderMessageQueue get(String instanceURI)
    {
        return this.queues.get(instanceURI);
    }

    /**
     * @param instance the instance
     * @return the queue associated with the instance, created and started if there was none
     * @throws ReplicationException when failing to start the queue
     */
    public ReplicationSenderMessageQueue getOrCreate(ReplicationInstance instance) throws ReplicationException
    {
        try {
            return this.queues.computeIfAbsent(instance.getURI(), uri -> createQueue(instance));
        } catch (QueueStartException e) {
            throw e.getCause();
        }
    }

    private ReplicationSenderMessageQueue createQueue(ReplicationInstance instance)
    {
        ReplicationSenderMessageQueue queue = this.queueProvider.get();

        try {
            queue.start(instance);
        } catch (ReplicationException e) {
            throw new QueueStartException(e);
        }

        return queue;
    }

    /**
     * Remove any waiting message from the queues associated with the passed instance, on all cluster nodes.
     * 
     * @param instance the instance
     */
    public void purge(ReplicationInstance instance)
    {
        // Each cluster node has its own queue, the action is executed on each of them (including the current one) by
        // ReplicationSenderQueueListener
        this.observation.notify(new ReplicationSenderQueueEvent(instance.getURI(), Action.PURGE), null);
    }

    /**
     * Force the queues associated with the passed instance to resume sending messages, on all cluster nodes.
     * 
     * @param instance the instance
     */
    public void wakeUp(ReplicationInstance instance)
    {
        // Each cluster node has its own queue, the action is executed on each of them (including the current one) by
        // ReplicationSenderQueueListener
        this.observation.notify(new ReplicationSenderQueueEvent(instance.getURI(), Action.WAKE_UP), null);
    }

    /**
     * @return all the queues
     */
    public Collection<ReplicationSenderMessageQueue> getAll()
    {
        return this.queues.values();
    }
}
