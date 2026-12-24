package com.prosilion.superconductor;

import com.prosilion.nostr.event.BadgeAwardCanonicalEvent;
import com.prosilion.nostr.event.BadgeDefinitionGenericEvent;
import com.prosilion.nostr.event.FormulaEvent;
import com.prosilion.nostr.event.curated.BadgeDefinitionReputationEvent;
import com.prosilion.nostr.event.curated.CuratedBadgeAwardCanonicalEvent;
import com.prosilion.nostr.event.curated.CuratedFormulaEvent;
import com.prosilion.nostr.event.internal.Relay;
import com.prosilion.nostr.tag.AddressTag;
import com.prosilion.nostr.tag.EventTag;
import com.prosilion.nostr.tag.PubKeyTag;
import com.prosilion.nostr.tag.ReferenceTag;
import com.prosilion.nostr.tag.SetsPairedEvent;
import com.prosilion.nostr.user.Identity;
import com.prosilion.nostr.util.Util;
import com.prosilion.superconductor.autoconfigure.curation.service.CacheCuratedBadgeAwardCanonicalEventServiceIF;
import com.prosilion.superconductor.base.BaseIntegrationTestDirtiesContextFixtures;
import com.prosilion.superconductor.base.cache.CacheServiceIF;
import java.util.List;
import java.util.Optional;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

import static com.prosilion.superconductor.base.service.event.plugin.kind.type.SuperconductorKindType.BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Slf4j
public abstract class BaseCacheCuratedBadgeAwardCanonicalEventServiceIT extends BaseIntegrationTestDirtiesContextFixtures {
  private final CacheCuratedBadgeAwardCanonicalEventServiceIF cacheCuratedBadgeAwardCanonicalEventServiceIF;
  private final CacheServiceIF cacheServiceIF;
  private final Relay relay;

  CuratedBadgeAwardCanonicalEvent curationSetsUpvoteEvent;

  public BaseCacheCuratedBadgeAwardCanonicalEventServiceIT(
     @Value("${superconductor.relay.url}") String relayUrl,
     @NonNull Identity superconductorInstanceIdentity,
     @NonNull CacheServiceIF cacheServiceIF,
     @NonNull CacheCuratedBadgeAwardCanonicalEventServiceIF cacheCuratedBadgeAwardCanonicalEventServiceIF) {
    super(superconductorInstanceIdentity);
    this.cacheCuratedBadgeAwardCanonicalEventServiceIF = cacheCuratedBadgeAwardCanonicalEventServiceIF;
    this.cacheServiceIF = cacheServiceIF;
    this.relay = new Relay(relayUrl);

    BadgeDefinitionGenericEvent awardUpvoteDefinitionEvent = new BadgeDefinitionGenericEvent(
       upvoteDefnCreator, upvoteIdentifierTag, relay);

    CuratedFormulaEvent plusOneCuratedFormulaEvent = new CuratedFormulaEvent(aImgIdentity,
       new FormulaEvent(formulaCreator, formulaPlusOneIdentifierTag, awardUpvoteDefinitionEvent, PLUS_ONE_FORMULA, relay),
       new ReferenceTag(relayUrl),
       relay);

    BadgeAwardCanonicalEvent badgeAwardUpvoteEvent = new BadgeAwardCanonicalEvent(
       submitter,
       recipient.getPublicKey(),
       awardUpvoteDefinitionEvent,
       relay);

    BadgeDefinitionReputationEvent badgeDefinitionReputationEventPlusOneFormula = new BadgeDefinitionReputationEvent(
       superconductorInstanceIdentity,
       repDefnCreator.getPublicKey(),
       reputationIdentifierTag,
       BADGE_DEFINITION_REPUTATION_EXTERNAL_IDENTITY_TAG,
       relay,
       plusOneCuratedFormulaEvent);

    AddressTag badgeDefnEventAsAddressTag = badgeAwardUpvoteEvent.getBadgeDefinitionEvent().asAddressableEventAddressTag();

    SetsPairedEvent setsPairedEvents = new SetsPairedEvent(
       badgeDefnEventAsAddressTag,
       new EventTag(badgeAwardUpvoteEvent.getId(), badgeAwardUpvoteEvent.getRelay().map(Relay::getUrl).orElse(null)));

    this.curationSetsUpvoteEvent = new CuratedBadgeAwardCanonicalEvent(
       superconductorInstanceIdentity,
       badgeAwardUpvoteEvent,
       new ReferenceTag(awardUpvoteDefinitionEvent.getRelay().map(Relay::getUrl).orElseThrow()),
       new ReferenceTag(badgeAwardUpvoteEvent.getRelay().map(Relay::getUrl).orElseThrow()),
       relay);
    cacheServiceIF.save(curationSetsUpvoteEvent);
  }

  @Test
  public void testGetEventByPubKeyTag() {
    List<CuratedBadgeAwardCanonicalEvent> byPubKeyTag = cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getBy(
          new PubKeyTag(curationSetsUpvoteEvent.getAwardRecipientPublicKey()));
    assertEquals(1, byPubKeyTag.size());
    assertEquals(curationSetsUpvoteEvent, byPubKeyTag.getFirst());
  }

  @Test
  public void testGetEventByPubKeyTagEventTag() {
    Optional<CuratedBadgeAwardCanonicalEvent> byPubKeyTagEventTag = cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getBy(
          new PubKeyTag(curationSetsUpvoteEvent.getAwardRecipientPublicKey()),
          curationSetsUpvoteEvent.getEventTag());
    assertTrue(byPubKeyTagEventTag.isPresent());
  }

  @Test
  public void testGetEventByPubKeyTagIdentifierTag() {
    List<CuratedBadgeAwardCanonicalEvent> byPubKeyTagIdentifierTag = cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getBy(new PubKeyTag(curationSetsUpvoteEvent.getAwardRecipientPublicKey()), curationSetsUpvoteEvent.getIdentifierTag());
    assertEquals(1, byPubKeyTagIdentifierTag.size());
    assertEquals(curationSetsUpvoteEvent, byPubKeyTagIdentifierTag.getFirst());
  }

  @Test
  public void testGetEventByPubKeyTagAddressTag() {
    Optional<CuratedBadgeAwardCanonicalEvent> actual =
       cacheCuratedBadgeAwardCanonicalEventServiceIF.getBy(
          new PubKeyTag(curationSetsUpvoteEvent.getAwardRecipientPublicKey()),
          curationSetsUpvoteEvent.getAddressTag());

    assertEquals(curationSetsUpvoteEvent, actual.orElseThrow());
  }

  @Test
  public void testGetEventByEventTag() {
    Optional<CuratedBadgeAwardCanonicalEvent> byPubKeyTagIdentifierTag = cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getByDirect(curationSetsUpvoteEvent.getEventTag());
    assertTrue(byPubKeyTagIdentifierTag.isPresent());
    assertEquals(curationSetsUpvoteEvent, byPubKeyTagIdentifierTag.get());
  }

  @Test
  public void testGetByDirectEventTagFromBackingServiceAfterLocalMiss() {
    BadgeAwardCanonicalEvent badgeAwardCanonicalEvent =
       createAndSaveBackingBadgeAward();
    EventTag eventTag = new EventTag(
       badgeAwardCanonicalEvent.getId(),
       badgeAwardCanonicalEvent.getRelay().map(Relay::getUrl).orElseThrow());

    CuratedBadgeAwardCanonicalEvent actual =
       cacheCuratedBadgeAwardCanonicalEventServiceIF.getByDirect(eventTag).orElseThrow();

    assertEquals(eventTag, actual.getEventTag());
    assertEquals(actual, cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getByExpanded(
          new EventTag(
             actual.getId(),
             relay.getUrl()))
       .orElseThrow());
  }

  @Test
  public void testGetByDirectAddressTagFromBackingServiceAfterLocalMiss() {
    BadgeAwardCanonicalEvent badgeAwardCanonicalEvent =
       createAndSaveBackingBadgeAward();
    AddressTag addressTag =
       badgeAwardCanonicalEvent.getBadgeDefinitionEvent().asAddressableEventAddressTag();

    CuratedBadgeAwardCanonicalEvent actual =
       cacheCuratedBadgeAwardCanonicalEventServiceIF.getByDirect(addressTag).orElseThrow();

    assertEquals(badgeAwardCanonicalEvent.getId(), actual.getEventTag().getEventId());
//    assertEquals(actual, cacheCuratedBadgeAwardCanonicalEventServiceIF
//       .getEvent(actual.getId(), relay)
//       .orElseThrow());
  }

  @Test
  public void testGetEventByEventIdRelay() {
    String eventId = curationSetsUpvoteEvent.getEventId();
    Optional<CuratedBadgeAwardCanonicalEvent> byEventIdRelay = cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getByExpanded(new EventTag(eventId, relay.getUrl()));
    assertTrue(byEventIdRelay.isPresent());
    assertEquals(curationSetsUpvoteEvent, byEventIdRelay.get());

    Optional<CuratedBadgeAwardCanonicalEvent> byEventIdNonExistentRelay = cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getByExpanded(new EventTag(eventId, "ws://localhost-non-existent:5555"));
    assertTrue(byEventIdNonExistentRelay.isPresent());
    assertEquals(curationSetsUpvoteEvent, byEventIdNonExistentRelay.get());
  }

  @Test
  public void testNonExistentEventIdReturnsEmptyOptional() {
    String nonExistentEventId = Util.generateRandomHex64String();
    assertEquals(Optional.empty(), cacheCuratedBadgeAwardCanonicalEventServiceIF
       .getByExpanded(
          new EventTag(
             nonExistentEventId,
             relay.getUrl())));
  }

  private BadgeAwardCanonicalEvent createAndSaveBackingBadgeAward() {
    BadgeDefinitionGenericEvent badgeDefinitionGenericEvent =
       new BadgeDefinitionGenericEvent(
          Identity.generateRandomIdentity(),
          upvoteIdentifierTag,
          relay);
    BadgeAwardCanonicalEvent badgeAwardCanonicalEvent =
       new BadgeAwardCanonicalEvent(
          Identity.generateRandomIdentity(),
          recipient.getPublicKey(),
          badgeDefinitionGenericEvent,
          relay);
    cacheServiceIF.save(badgeDefinitionGenericEvent);
    cacheServiceIF.save(badgeAwardCanonicalEvent);
    return badgeAwardCanonicalEvent;
  }
}
