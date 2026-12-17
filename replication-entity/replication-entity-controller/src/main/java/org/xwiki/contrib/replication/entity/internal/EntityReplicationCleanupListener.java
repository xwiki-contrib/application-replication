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
package org.xwiki.contrib.replication.entity.internal;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.xwiki.bridge.event.DocumentDeletedEvent;
import org.xwiki.bridge.event.WikiDeletedEvent;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.replication.event.ReplicationInstanceRegisteredEvent;
import org.xwiki.contrib.replication.event.ReplicationInstanceUnregisteredEvent;
import org.xwiki.model.reference.EntityReference;
import org.xwiki.observation.AbstractEventListener;
import org.xwiki.observation.event.Event;
import org.xwiki.security.SecurityReferenceFactory;
import org.xwiki.security.authorization.cache.SecurityCache;

import com.xpn.xwiki.doc.XWikiDocument;

/**
 * Register the entity replication mapping.
 *
 * @version $Id: f9ed06c92322e4b3ba6505fc7b87ea7a142d246d $
 */
@Component
@Named(EntityReplicationCleanupListener.NAME)
@Singleton
public class EntityReplicationCleanupListener extends AbstractEventListener
{
    /**
     * The name of this event listener (and its component hint at the same time).
     */
    public static final String NAME = "EntityReplicationCleanupListener";

    @Inject
    private EntityReplicationCache cache;

    @Inject
    private Provider<EntityReplicationStore> storeProvider;

    @Inject
    private Provider<SecurityCache> securityCacheProvider;

    @Inject
    private Provider<SecurityReferenceFactory> securityReferenceFactoryProvider;

    /**
     * Setup the listener.
     */
    public EntityReplicationCleanupListener()
    {
        super(NAME, new ReplicationInstanceRegisteredEvent(),
            new ReplicationInstanceUnregisteredEvent(), new DocumentDeletedEvent(), new WikiDeletedEvent(),
            new EntityReplicationConfigurationChangedEvent());
    }

    @Override
    public void onEvent(Event event, Object source, Object data)
    {
        // Clean the store
        if (event instanceof ReplicationInstanceUnregisteredEvent) {
            // Remove any entry associated to an instance which is not replicated anymore
            this.storeProvider.get().deleteInstance(((ReplicationInstanceUnregisteredEvent) event).getURI());
        } else if (event instanceof EntityReplicationConfigurationChangedEvent) {
            onConfigurationChanged(((EntityReplicationConfigurationChangedEvent) event).getReference());
        } else if (event instanceof DocumentDeletedEvent) {
            // TODO: remove the entity configuration from the store ?
            this.cache.onDelete(((XWikiDocument) source).getDocumentReference());
        } else {
            this.cache.removeAll();
        }
    }

    private void onConfigurationChanged(EntityReference reference)
    {
        // Forget the previous configuration of the entity
        // It must be done before invalidating the security cache: rights being computed with the previous configuration
        // block the security cache invalidation until they are cached (so they are removed right after), and rights
        // computed after it get the new configuration
        this.cache.remove(this.cache.toEntityId(reference));

        // Forget the rights computed with the previous configuration (the RECEIVE_ONLY direction and the REFERENCE
        // level prevent editing, see DocumentReplicationSecurityEntryReaderExtra), for the entity and its children
        this.securityCacheProvider.get()
            .remove(this.securityReferenceFactoryProvider.get().newEntityReference(reference));
    }
}
