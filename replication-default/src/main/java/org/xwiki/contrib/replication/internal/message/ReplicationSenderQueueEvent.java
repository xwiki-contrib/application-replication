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

import java.io.Serializable;

import org.xwiki.observation.event.Event;

/**
 * Event triggered to execute an action on the sending queues associated with an instance. Each cluster node has its own
 * sending queue, and the action is executed on all of them (including the one of the current cluster node) by
 * {@link ReplicationSenderQueueListener}.
 * <p>
 * The following information are also sent:
 * <ul>
 * <li>source: null</li>
 * <li>data: null</li>
 * </ul>
 * 
 * @version $Id$
 * @since 2.4.3
 */
public class ReplicationSenderQueueEvent implements Event, Serializable
{
    /**
     * The action to execute on the queue.
     * 
     * @version $Id$
     */
    public enum Action
    {
        /**
         * Remove any waiting message from the queue.
         */
        PURGE
        {
            @Override
            public void execute(ReplicationSenderMessageQueue queue)
            {
                queue.purge();
            }
        },

        /**
         * Force the queue to resume sending messages.
         */
        WAKE_UP
        {
            @Override
            public void execute(ReplicationSenderMessageQueue queue)
            {
                queue.wakeUp();
            }
        };

        /**
         * @param queue the queue on which to execute the action
         */
        public abstract void execute(ReplicationSenderMessageQueue queue);
    }

    private static final long serialVersionUID = 1L;

    private String instanceURI;

    private Action action;

    /**
     * Listener to all actions.
     */
    public ReplicationSenderQueueEvent()
    {
    }

    /**
     * @param instanceURI the URI of the instance associated with the queue
     * @param action the action to execute on the queue
     */
    public ReplicationSenderQueueEvent(String instanceURI, Action action)
    {
        this.instanceURI = instanceURI;
        this.action = action;
    }

    /**
     * @return the URI of the instance associated with the queue
     */
    public String getInstanceURI()
    {
        return this.instanceURI;
    }

    /**
     * @return the action to execute on the queue
     */
    public Action getAction()
    {
        return this.action;
    }

    @Override
    public boolean matches(Object otherEvent)
    {
        return otherEvent instanceof ReplicationSenderQueueEvent;
    }
}
