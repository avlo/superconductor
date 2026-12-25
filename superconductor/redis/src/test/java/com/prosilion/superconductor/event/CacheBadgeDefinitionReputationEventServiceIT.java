package com.prosilion.superconductor.event;

import com.prosilion.nostr.event.BadgeAwardCanonicalEvent;
import com.prosilion.nostr.event.BadgeDefinitionGenericEvent;
import com.prosilion.nostr.event.EventIF;
import com.prosilion.nostr.event.FormulaEvent;
import com.prosilion.nostr.event.curated.BadgeDefinitionReputationEvent;
import com.prosilion.nostr.event.curated.CuratedBadgeAwardCanonicalEvent;
import com.prosilion.nostr.event.curated.CuratedBadgeDefinitionGenericEvent;
import com.prosilion.nostr.event.curated.CuratedFormulaEvent;
import com.prosilion.nostr.event.internal.Relay;
import com.prosilion.nostr.message.EventMessage;
import com.prosilion.nostr.tag.AddressTag;
import com.prosilion.nostr.tag.EventTag;
import com.prosilion.nostr.tag.IdentifierTag;
import com.prosilion.nostr.tag.PubKeyTag;
import com.prosilion.nostr.tag.ReferenceTag;
import com.prosilion.nostr.tag.RelayTag;
import com.prosilion.nostr.user.Identity;
import com.prosilion.superconductor.autoconfigure.curation.service.CacheCuratedBadgeDefinitionGenericEventServiceIF;
import com.prosilion.superconductor.autoconfigure.curation.service.CacheCuratedFormulaEventServiceIF;
import com.prosilion.superconductor.autoconfigure.curation.service.event.definition.CacheBadgeDefinitionReputationEventService;
import com.prosilion.superconductor.autoconfigure.curation.service.event.formula.CacheCuratedFormulaEventService;
import com.prosilion.superconductor.base.BaseIntegrationTestDirtiesContextFixtures;
import com.prosilion.superconductor.base.cache.CacheServiceIF;
import com.prosilion.superconductor.base.cache.tag.CacheKindAddressTagServiceIF;
import com.prosilion.superconductor.base.cache.tag.CacheReferenceAddressTagServiceIF;
import com.prosilion.superconductor.base.cache.tag.CacheReferenceEventTagServiceIF;
import com.prosilion.superconductor.base.service.event.CacheFormulaEventServiceIF;
import com.prosilion.superconductor.base.service.event.EventServiceIF;
import io.github.tobi.laa.spring.boot.embedded.redis.standalone.EmbeddedRedisStandalone;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import java.util.List;
import java.util.Optional;
import static com.prosilion.superconductor.base.service.event.plugin.kind.type.SuperconductorKindType.BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

@Slf4j
@EmbeddedRedisStandalone
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
   "superconductor.event.curation.active=true"
})
public class CacheBadgeDefinitionReputationEventServiceIT extends BaseIntegrationTestDirtiesContextFixtures {
  private final CuratedFormulaEvent plusOneCuratedFormulaEvent;
  private final CuratedFormulaEvent minusOneCuratedFormulaEvent;
  private final CacheBadgeDefinitionReputationEventService cacheBadgeDefinitionReputationEventService;

  private final Relay relay;
  private final EventServiceIF eventServiceIF;

  BadgeDefinitionGenericEvent badgeDefinitionDownvoteEvent;

  BadgeAwardCanonicalEvent badgeAwardDownvoteEvent;
  private final CuratedBadgeDefinitionGenericEvent curatedBadgeDefinitionDownvoteEvent;
  private final CuratedBadgeDefinitionGenericEvent curatedBadgeDefinitionUpvoteEvent;

  CacheServiceIF cacheServiceIF;

  @Autowired
  public CacheBadgeDefinitionReputationEventServiceIT(
     @Value("${superconductor.relay.url}") String relayUri,
     @NonNull Identity superconductorInstanceIdentity,
     @NonNull CacheServiceIF cacheServiceIF,
     @NonNull @Qualifier("eventService") EventServiceIF eventServiceIF,
     @NonNull @Qualifier("cacheBadgeDefinitionReputationEventService") CacheBadgeDefinitionReputationEventService cacheBadgeDefinitionReputationEventService,
     @NonNull @Qualifier("cacheCuratedFormulaEventService") CacheCuratedFormulaEventService cacheCuratedFormulaEventService) {
    super(superconductorInstanceIdentity);
    this.eventServiceIF = eventServiceIF;
    this.cacheServiceIF = cacheServiceIF;
    this.cacheBadgeDefinitionReputationEventService = cacheBadgeDefinitionReputationEventService;
    this.relay = new Relay(relayUri);

    BadgeDefinitionGenericEvent badgeDefinitionUpvoteEvent = new BadgeDefinitionGenericEvent(upvoteDefnCreator, upvoteIdentifierTag, relay);
    cacheServiceIF.save(badgeDefinitionUpvoteEvent);

    BadgeAwardCanonicalEvent badgeAwardUpvoteEvent = new BadgeAwardCanonicalEvent(
       submitter,
       recipient.getPublicKey(),
       badgeDefinitionUpvoteEvent,
       relay);
    cacheServiceIF.save(badgeAwardUpvoteEvent);

    this.curatedBadgeDefinitionUpvoteEvent = new CuratedBadgeDefinitionGenericEvent(
       superconductorInstanceIdentity,
       badgeAwardUpvoteEvent.getBadgeDefinitionEvent(),
       new ReferenceTag(badgeAwardUpvoteEvent.requireFirstTag(RelayTag.class).getRelay().getUrl()),
       badgeAwardUpvoteEvent.requireFirstTag(RelayTag.class).getRelay());
    cacheServiceIF.save(curatedBadgeDefinitionUpvoteEvent);

    this.badgeDefinitionDownvoteEvent = new BadgeDefinitionGenericEvent(upvoteDefnCreator, downvoteIdentifierTag, relay);
    cacheServiceIF.save(this.badgeDefinitionDownvoteEvent);

    this.badgeAwardDownvoteEvent = new BadgeAwardCanonicalEvent(
       submitter,
       recipient.getPublicKey(),
       badgeDefinitionDownvoteEvent,
       relay);
    cacheServiceIF.save(badgeAwardDownvoteEvent);

    this.curatedBadgeDefinitionDownvoteEvent = new CuratedBadgeDefinitionGenericEvent(
       superconductorInstanceIdentity,
       badgeAwardDownvoteEvent.getBadgeDefinitionEvent(),
       new ReferenceTag(badgeAwardDownvoteEvent.requireFirstTag(RelayTag.class).getRelay().getUrl()),
       badgeAwardDownvoteEvent.requireFirstTag(RelayTag.class).getRelay());
    cacheServiceIF.save(curatedBadgeDefinitionDownvoteEvent);

    FormulaEvent formulaPlusOneEvent = new FormulaEvent(
       formulaCreator,
       formulaPlusOneIdentifierTag,
       badgeDefinitionUpvoteEvent,
       PLUS_ONE_FORMULA,
       relay);
    eventServiceIF.processIncomingEvent(new EventMessage(formulaPlusOneEvent), relay);
    this.plusOneCuratedFormulaEvent = cacheCuratedFormulaEventService.getByDirect(
       new EventTag(formulaPlusOneEvent.getId())).orElseThrow();

    FormulaEvent formulaMinusOneEvent = new FormulaEvent(
       formulaCreator,
       formulaMinusOneIdentifierTag,
       badgeDefinitionDownvoteEvent,
       MINUS_ONE_FORMULA,
       relay);
    eventServiceIF.processIncomingEvent(new EventMessage(formulaMinusOneEvent), relay);
    this.minusOneCuratedFormulaEvent = cacheCuratedFormulaEventService.getByDirect(
       new EventTag(formulaMinusOneEvent.getId())).orElseThrow();
  }

  @Test
  public void testSaveBadgeDefinitionReputationEventUpvote() {
    BadgeDefinitionReputationEvent badgeDefinitionReputationEventPlusOneFormula = new BadgeDefinitionReputationEvent(
       superconductorInstanceIdentity,
       repDefnCreator.getPublicKey(),
       reputationIdentifierTag,
       BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG,
       relay,
       plusOneCuratedFormulaEvent);

    eventServiceIF.processIncomingEvent(new EventMessage(badgeDefinitionReputationEventPlusOneFormula), relay);
    BadgeDefinitionReputationEvent dbRepDefnEvent = cacheBadgeDefinitionReputationEventService.getEvent(badgeDefinitionReputationEventPlusOneFormula.getId(), relay).orElseThrow();
    assertTrue(dbRepDefnEvent.getCuratedFormulaEvents().contains(plusOneCuratedFormulaEvent));
    assertEquals(reputationIdentifierTag, dbRepDefnEvent.getIdentifierTag());
    assertEquals(BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG, dbRepDefnEvent.getExternalIdentityTag());
    assertEquals(badgeDefinitionReputationEventPlusOneFormula, dbRepDefnEvent);

    assertTrue(dbRepDefnEvent.getCuratedFormulaEvents().stream()
       .map(CuratedFormulaEvent::getFormula)
       .toList().contains(PLUS_ONE_FORMULA));

    assertTrue(dbRepDefnEvent.getCuratedFormulaEvents().stream()
       .map(CuratedFormulaEvent::getAddressTag)
       .map(AddressTag::getIdentifierTag)
       .map(IdentifierTag::getUuid).toList().contains(FORMULA_PLUS_ONE_UUID));

    BadgeDefinitionReputationEvent badgeDefinitionReputationEventPlusOneMinusOne = new BadgeDefinitionReputationEvent(
       superconductorInstanceIdentity,
       repDefnCreator.getPublicKey(),
       reputationIdentifierTag,
       BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG,
       relay,
       List.of(plusOneCuratedFormulaEvent, minusOneCuratedFormulaEvent));

//    assertThrows(NostrException.class, () -> cacheBadgeDefinitionReputationEventService.materialize(badgeDefinitionReputationEventPlusOneMinusOne.asGenericEventRecord()));

    eventServiceIF.processIncomingEvent(new EventMessage(badgeDefinitionReputationEventPlusOneMinusOne), relay);

    BadgeDefinitionReputationEvent dbRepDefnEventPlusMinus = cacheBadgeDefinitionReputationEventService.getEvent(badgeDefinitionReputationEventPlusOneMinusOne.getId(), relay).orElseThrow();
    assertTrue(dbRepDefnEventPlusMinus.getCuratedFormulaEvents().contains(plusOneCuratedFormulaEvent));
    assertTrue(dbRepDefnEventPlusMinus.getCuratedFormulaEvents().contains(minusOneCuratedFormulaEvent));
    assertEquals(reputationIdentifierTag, dbRepDefnEventPlusMinus.getIdentifierTag());
    assertEquals(BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG, dbRepDefnEventPlusMinus.getExternalIdentityTag());
    assertEquals(badgeDefinitionReputationEventPlusOneMinusOne, dbRepDefnEventPlusMinus);
    assertTrue(dbRepDefnEventPlusMinus.getCuratedFormulaEvents().stream()
       .map(CuratedFormulaEvent::getFormula)
       .toList().contains(MINUS_ONE_FORMULA));
    assertTrue(dbRepDefnEventPlusMinus.getCuratedFormulaEvents().stream()
       .map(CuratedFormulaEvent::getAddressTag)
       .map(AddressTag::getIdentifierTag)
       .toList().contains(formulaMinusOneIdentifierTag));

    BadgeDefinitionReputationEvent reconstructed = cacheBadgeDefinitionReputationEventService.materialize(badgeDefinitionReputationEventPlusOneMinusOne.asGenericEventRecord()).orElseThrow();
    assertEquals(dbRepDefnEventPlusMinus, reconstructed);

    CuratedBadgeAwardCanonicalEvent curatedBadgeAwardDownvoteEvent = new CuratedBadgeAwardCanonicalEvent(
       superconductorInstanceIdentity,
       badgeAwardDownvoteEvent,
       curatedBadgeDefinitionDownvoteEvent,
       new ReferenceTag(relay.getUrl()),
       relay);

    List<BadgeDefinitionReputationEvent> byMatching = cacheBadgeDefinitionReputationEventService.findByMatching(curatedBadgeAwardDownvoteEvent);
    assertEquals(1, byMatching.size());
    assertEquals(dbRepDefnEventPlusMinus, byMatching.getFirst());
  }

  @Test
  void testConstructorRejectsNullDependencies() {
    CacheServiceIF cacheServiceIF = mock(CacheServiceIF.class);
    CacheReferenceEventTagServiceIF cacheReferenceEventTagServiceIF =
       mock(CacheReferenceEventTagServiceIF.class);
    CacheReferenceAddressTagServiceIF cacheReferenceAddressTagServiceIF =
       mock(CacheReferenceAddressTagServiceIF.class);
    CacheFormulaEventServiceIF cacheFormulaEventServiceIF =
       mock(CacheFormulaEventServiceIF.class);
    CacheCuratedFormulaEventServiceIF cacheCuratedFormulaEventServiceIF =
       mock(CacheCuratedFormulaEventServiceIF.class);
    CacheKindAddressTagServiceIF cacheKindAddressTagServiceIF =
       mock(CacheKindAddressTagServiceIF.class);
    CacheCuratedBadgeDefinitionGenericEventServiceIF cacheCuratedBadgeDefinitionGenericEventServiceIF =
       mock(CacheCuratedBadgeDefinitionGenericEventServiceIF.class);

    assertThrows(NullPointerException.class, () -> new CacheBadgeDefinitionReputationEventService(
       null,
       cacheReferenceEventTagServiceIF,
       cacheReferenceAddressTagServiceIF,
       cacheFormulaEventServiceIF,
       cacheCuratedFormulaEventServiceIF,
       cacheCuratedBadgeDefinitionGenericEventServiceIF,
       cacheKindAddressTagServiceIF));
    assertThrows(NullPointerException.class, () -> new CacheBadgeDefinitionReputationEventService(
       cacheServiceIF,
       null,
       cacheReferenceAddressTagServiceIF,
       cacheFormulaEventServiceIF,
       cacheCuratedFormulaEventServiceIF,
       cacheCuratedBadgeDefinitionGenericEventServiceIF,
       cacheKindAddressTagServiceIF));
    assertThrows(NullPointerException.class, () -> new CacheBadgeDefinitionReputationEventService(
       cacheServiceIF,
       cacheReferenceEventTagServiceIF,
       null,
       cacheFormulaEventServiceIF,
       cacheCuratedFormulaEventServiceIF,
       cacheCuratedBadgeDefinitionGenericEventServiceIF,
       cacheKindAddressTagServiceIF));
    assertThrows(NullPointerException.class, () -> new CacheBadgeDefinitionReputationEventService(
       cacheServiceIF,
       cacheReferenceEventTagServiceIF,
       cacheReferenceAddressTagServiceIF,
       cacheFormulaEventServiceIF,
       null,
       cacheCuratedBadgeDefinitionGenericEventServiceIF,
       cacheKindAddressTagServiceIF));
    assertThrows(NullPointerException.class, () -> new CacheBadgeDefinitionReputationEventService(
       cacheServiceIF,
       cacheReferenceEventTagServiceIF,
       cacheReferenceAddressTagServiceIF,
       cacheFormulaEventServiceIF,
       cacheCuratedFormulaEventServiceIF,
       cacheCuratedBadgeDefinitionGenericEventServiceIF,
       null));
  }

  @Test
  void testMaterializeRejectsNullEvent() {
    assertThrows(NullPointerException.class, () ->
       cacheBadgeDefinitionReputationEventService.materialize((EventIF) null));
  }

  @Test
  void testGetEventRejectsNullParameters() {
    assertThrows(NullPointerException.class, () ->
       cacheBadgeDefinitionReputationEventService.getEvent(null, relay));
    assertThrows(NullPointerException.class, () ->
       cacheBadgeDefinitionReputationEventService.getEvent(plusOneCuratedFormulaEvent.getId(), null));
  }

  @Test
  void testGetByExpandedRejectsNullAddressTag() {
    assertThrows(NullPointerException.class, () ->
       cacheBadgeDefinitionReputationEventService.getByExpanded(null));
  }

  @Test
  void testGetByPubKeyTagAndIdentifierTagRejectsNullParameters() {
    PubKeyTag pubKeyTag = new PubKeyTag(repDefnCreator.getPublicKey());

    assertThrows(NullPointerException.class, () ->
       cacheBadgeDefinitionReputationEventService.getBy(null, reputationIdentifierTag));
    assertThrows(NullPointerException.class, () ->
       cacheBadgeDefinitionReputationEventService.getBy(pubKeyTag, null));
  }

  @Test
  void testGetByDirectRejectsNullAddressTag() {
    assertThrows(NullPointerException.class, () ->
       cacheBadgeDefinitionReputationEventService.getByDirect(null));
  }

  @Test
  void testGetByDirectAddressTag() {
    BadgeDefinitionReputationEvent expected = new BadgeDefinitionReputationEvent(
       repDefnCreator,
       superconductorInstanceIdentity.getPublicKey(),
       reputationIdentifierTag,
       BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG,
       relay,
       plusOneCuratedFormulaEvent);
    eventServiceIF.processIncomingEvent(new EventMessage(expected), relay);

    BadgeDefinitionReputationEvent actual = cacheBadgeDefinitionReputationEventService
       .getByDirect(plusOneCuratedFormulaEvent.asAddressableEventAddressTag())
       .orElseThrow();

    assertEquals(expected, actual);
  }

  @Test
  public void testGetByPubKeyTagIdentifierTag() {
    BadgeDefinitionReputationEvent expected = new BadgeDefinitionReputationEvent(
       superconductorInstanceIdentity,
       repDefnCreator.getPublicKey(),
       reputationIdentifierTag,
       BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG,
       relay,
       plusOneCuratedFormulaEvent);

    eventServiceIF.processIncomingEvent(new EventMessage(expected), relay);

    Optional<BadgeDefinitionReputationEvent> actual =
       cacheBadgeDefinitionReputationEventService.getBy(
          new PubKeyTag(repDefnCreator.getPublicKey()), reputationIdentifierTag);

    assertTrue(actual.isPresent());
    assertEquals(expected.getId(), actual.map(BadgeDefinitionGenericEvent::getId).orElseThrow());
    assertEquals(expected, actual.orElseThrow());
  }
}
