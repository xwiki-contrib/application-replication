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

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.observation.ObservationManager;
import org.xwiki.observation.internal.DefaultObservationManager;
import org.xwiki.security.SecurityReference;
import org.xwiki.security.SecurityReferenceFactory;
import org.xwiki.security.authorization.cache.SecurityCache;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectComponentManager;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.test.mockito.MockitoComponentManager;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Validate {@link EntityReplicationStore} and {@link EntityReplicationCleanupListener}.
 * 
 * @version $Id$
 */
@ComponentTest
@ComponentList({DefaultObservationManager.class, EntityReplicationCleanupListener.class})
class EntityReplicationStoreTest
{
    private static final DocumentReference DOCUMENT = new DocumentReference("wiki", "space", "page");

    private static final long ENTITY_ID = 42;

    @InjectMockComponents
    private EntityReplicationStore store;

    @MockComponent
    private EntityReplicationStoreHibernate hibernate;

    @MockComponent
    private EntityReplicationCache cache;

    @MockComponent
    private SecurityCache securityCache;

    @MockComponent
    private SecurityReferenceFactory securityReferenceFactory;

    @InjectComponentManager
    private MockitoComponentManager componentManager;

    private final SecurityReference securityReference = mock(SecurityReference.class);

    @BeforeEach
    void beforeEach()
    {
        when(this.cache.toEntityId(DOCUMENT)).thenReturn(ENTITY_ID);
        when(this.securityReferenceFactory.newEntityReference(DOCUMENT)).thenReturn(this.securityReference);
    }

    private void assertConfigurationForgotten()
    {
        // The configuration previously cached for the entity is forgotten
        verify(this.cache).remove(ENTITY_ID);
        // So are the rights computed with it
        verify(this.securityCache).remove(this.securityReference);
    }

    @Test
    void storeHibernateEntityReplication() throws Exception
    {
        this.store.storeHibernateEntityReplication(DOCUMENT, List.of());

        verify(this.hibernate).storeHibernateEntityReplication("wiki", ENTITY_ID, List.of());
        assertConfigurationForgotten();
    }

    @Test
    void configurationChangedOnAnotherClusterNode() throws Exception
    {
        // The remote observation manager notifies the events received from other cluster nodes locally
        this.componentManager.<ObservationManager>getInstance(ObservationManager.class)
            .notify(new EntityReplicationConfigurationChangedEvent(DOCUMENT), null);

        assertConfigurationForgotten();
    }
}
