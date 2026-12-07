package com.prosilion.superconductor.autoconfigure.curation.plugin.kind.type;

import com.prosilion.nostr.event.EventIF;
import com.prosilion.nostr.event.FollowSetsEvent;
import com.prosilion.nostr.event.GenericEventRecord;
import com.prosilion.nostr.event.curated.BadgeAwardReputationEvent;
import com.prosilion.nostr.event.curated.BadgeDefinitionReputationEvent;
import com.prosilion.nostr.event.curated.BadgeSetsEvent;
import com.prosilion.nostr.event.curated.CuratedBadgeAwardCanonicalEvent;
import com.prosilion.nostr.event.internal.Relay;
import com.prosilion.nostr.tag.AddressTag;
import com.prosilion.nostr.tag.PubKeyTag;
import com.prosilion.nostr.user.Identity;
import com.prosilion.nostr.user.PublicKey;
import com.prosilion.superconductor.autoconfigure.curation.service.CacheFollowSetsEventServiceIF;
import com.prosilion.superconductor.autoconfigure.curation.service.ReputationCalculationServiceIF;
import com.prosilion.superconductor.base.cache.CacheServiceIF;
import com.prosilion.superconductor.base.service.event.DeleteEventServiceIF;
import com.prosilion.superconductor.base.service.event.plugin.kind.type.EventKindTypePluginIF;
import com.prosilion.superconductor.base.service.event.plugin.kind.type.PublishingEventKindTypePlugin;
import static com.prosilion.superconductor.base.service.event.plugin.kind.type.SuperconductorKindType.BADGE_AWARD_REPUTATION_EXTERNAL_IDENTITY_TAG;
import com.prosilion.superconductor.base.service.request.subscriber.NotifierService;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Slf4j
// our SportsCar extends CarDecorator
public class BadgeAwardReputationEventKindTypePlugin extends PublishingEventKindTypePlugin {
  private final String superconductorRelayUrl;
  private final Identity superconductorInstanceIdentity;
  private final CacheFollowSetsEventServiceIF cacheFollowSetsEventServiceIF;
  private final ReputationCalculationServiceIF reputationCalculationServiceIF;
  private final DeleteEventServiceIF deleteEventServiceIF;
  CacheServiceIF cacheServiceIF;

  public BadgeAwardReputationEventKindTypePlugin(
     @NonNull String superconductorRelayUrl,
     @NonNull Identity superconductorInstanceIdentity,
     @NonNull NotifierService notifierService,
     @NonNull EventKindTypePluginIF eventKindTypePlugin,
     @NonNull ReputationCalculationServiceIF reputationCalculationServiceIF,
     @NonNull CacheFollowSetsEventServiceIF cacheFollowSetsEventServiceIF,
     @NonNull DeleteEventServiceIF deleteEventServiceIF,
     CacheServiceIF cacheServiceIF) {
    super(notifierService, eventKindTypePlugin);
    this.superconductorRelayUrl = superconductorRelayUrl;
    this.superconductorInstanceIdentity = superconductorInstanceIdentity;
    this.reputationCalculationServiceIF = reputationCalculationServiceIF;
    this.cacheFollowSetsEventServiceIF = cacheFollowSetsEventServiceIF;
    this.deleteEventServiceIF = deleteEventServiceIF;
    this.cacheServiceIF = cacheServiceIF;
    log.debug("using superconductorRelayUrl: [{}]", superconductorRelayUrl);
  }

  @Override
  public Optional<GenericEventRecord> processIncomingEvent(@NonNull EventIF incomingFollowSetsEventAsReputationEvent, @NonNull Relay relay) {
    log.debug("processing incoming incomingFollowSetsEventAsReputationEvent, Kind[{}]:{}\n{}",
       incomingFollowSetsEventAsReputationEvent.getKind().getValue(),
       incomingFollowSetsEventAsReputationEvent.getKind().getName().toUpperCase(),
       incomingFollowSetsEventAsReputationEvent.createPrettyPrintJson());

    FollowSetsEvent materializedIncomingFollowSetsEvent =
       cacheFollowSetsEventServiceIF.materialize(incomingFollowSetsEventAsReputationEvent).orElseThrow();
    log.debug("(0ofY) ... materializedIncomingFollowSetsEvent:\n{}", materializedIncomingFollowSetsEvent.createPrettyPrintJson());

    List<BadgeAwardReputationEvent> existingBadgeAwardReputationEvents =
       cacheFollowSetsEventServiceIF.getBadgeAwardReputationEvents(materializedIncomingFollowSetsEvent);

    Map<AddressTag, BadgeAwardReputationEvent> previousReputationEventsMappedByAddressTag = existingBadgeAwardReputationEvents.stream()
       .collect(Collectors.toMap(
          BadgeAwardReputationEvent::getAddressTag,
          Function.identity()));

    List<BadgeAwardReputationEvent> newReputationEvents =
       updateReputationEvents(
          materializedIncomingFollowSetsEvent,
          previousReputationEventsMappedByAddressTag);

    log.debug("(6ofY) ... newReputationEvent:\n  {}", newReputationEvents.stream().map(EventIF::createPrettyPrintJson));
//    TODO: possibly reverse order below
    existingBadgeAwardReputationEvents.forEach(this::deletePreviousBadgeAwardReputationEvent); // delete old

    List<GenericEventRecord> genericEventRecords = newReputationEvents.stream()
       .map(newReputationEvent ->
          super.processIncomingEvent(newReputationEvent, relay)).flatMap(Optional::stream).toList();

    return genericEventRecords.stream().findFirst();
  }

  private @NonNull List<BadgeAwardReputationEvent> updateReputationEvents(
     FollowSetsEvent materializedIncomingFollowSetsEvent,
     Map<AddressTag, BadgeAwardReputationEvent> previousReputationEventsMappedByAddressTag) {

    return materializedIncomingFollowSetsEvent.getBadgeSetsEventList().stream()
       .map(badgeSetsEvent ->
       {
         Optional<BadgeAwardReputationEvent> badgeAwardReputationEvent =
            Optional.ofNullable(
               previousReputationEventsMappedByAddressTag
                  .get(badgeSetsEvent.getBadgeDefinitionReputationEvent().asAddressableEventAddressTag()));
         return badgeAwardReputationEvent
            .orElseGet(() ->
            {
              BadgeAwardReputationEvent newBadgeAwardReputationEvent = createNewBadgeAwardReputationEvent(materializedIncomingFollowSetsEvent, badgeSetsEvent);
              return newBadgeAwardReputationEvent;
            });
       })
       .map(previousReputationEvent ->
          calculateBadgeAwardReputationEvent(
             previousReputationEvent.getBadgeDefinitionEvent(),
             filterNewCuratedBadgeAwardCanonicalEvents(materializedIncomingFollowSetsEvent, previousReputationEvent.getAddressTag()),
             previousReputationEvent))
       .toList();
  }

  private List<CuratedBadgeAwardCanonicalEvent> filterNewCuratedBadgeAwardCanonicalEvents(FollowSetsEvent incomingFollowSetsEvent, AddressTag addressTag) {
    List<CuratedBadgeAwardCanonicalEvent> incomingBadgeSetsEventCuratedBadgeAwardCanonicalEventList =
       getCuratedBadgeAwardEventListOfMatchingBadgeDefnRepnEventFxn
          .apply(incomingFollowSetsEvent.getBadgeSetsEventList(), addressTag);

    Optional<FollowSetsEvent> awardRecipientExistingFollowSetsOpt = findAwardRecipientExistingFollowSets(incomingFollowSetsEvent);

    List<CuratedBadgeAwardCanonicalEvent> matchedExistingBadgeSetsEventCuratedBadgeAwardCanonicalEventList =
       awardRecipientExistingFollowSetsOpt.stream()
          .map(existingFollowSetsEvent ->
             getCuratedBadgeAwardEventListOfMatchingBadgeDefnRepnEventFxn.apply(existingFollowSetsEvent.getBadgeSetsEventList(), addressTag))
          .flatMap(Collection::stream).toList();

    List<CuratedBadgeAwardCanonicalEvent> uniqueNewCuratedBadgeAwardCanonicalEvents = new ArrayList<>((CollectionUtils.removeAll(
       matchedExistingBadgeSetsEventCuratedBadgeAwardCanonicalEventList,
       incomingBadgeSetsEventCuratedBadgeAwardCanonicalEventList)));

    List<CuratedBadgeAwardCanonicalEvent> uniqueNewCuratedBadgeAwardCanonicalEventsReverse = new ArrayList<>((CollectionUtils.removeAll(
       incomingBadgeSetsEventCuratedBadgeAwardCanonicalEventList,
       matchedExistingBadgeSetsEventCuratedBadgeAwardCanonicalEventList)));

    return uniqueNewCuratedBadgeAwardCanonicalEventsReverse;
  }

  private Optional<FollowSetsEvent> findAwardRecipientExistingFollowSets(FollowSetsEvent incomingFollowSetsEvent) {
    List<FollowSetsEvent> recipientExistingFollowSetsEvent = cacheFollowSetsEventServiceIF.getBy(new PubKeyTag(incomingFollowSetsEvent.getAwardRecipientPublicKey()));
    List<FollowSetsEvent> existingFollowSetsNotEqualToIncomingFollowSets = recipientExistingFollowSetsEvent.stream().filter(Predicate.not(incomingFollowSetsEvent::equals)).toList();

    if (existingFollowSetsNotEqualToIncomingFollowSets.size() > 1) {
//      throw new NostrException("found more than one follow sets for a given recipient");
      log.info("****** WARNING: found more than one follow sets for recipient [{}]", incomingFollowSetsEvent.getAwardRecipientPublicKey());
      log.info("****** WARNING: {}", existingFollowSetsNotEqualToIncomingFollowSets.stream().map(
         FollowSetsEvent::createPrettyPrintJson).collect(Collectors.joining(",\n")));
    }
    if (existingFollowSetsNotEqualToIncomingFollowSets.isEmpty()) {
      log.debug("no existing FollowSetsEvent found for recipient [{}], return Optional.empty()", incomingFollowSetsEvent.getAwardRecipientPublicKey());
    }

    Optional<FollowSetsEvent> max = existingFollowSetsNotEqualToIncomingFollowSets.stream().max(Comparator.comparing(FollowSetsEvent::getCreatedAt));
    return max;
  }

  private final BiFunction<List<BadgeSetsEvent>, AddressTag, List<CuratedBadgeAwardCanonicalEvent>> getCuratedBadgeAwardEventListOfMatchingBadgeDefnRepnEventFxn =
     (badgeSetsEventList, addressTag) ->
     {
       List<BadgeSetsEvent> matchingBadgeSetsEventListShouldOnlyBeOne = badgeSetsEventList.stream().filter(badgeSetsEvent ->
          badgeSetsEvent.getBadgeDefinitionReputationEvent().asAddressableEventAddressTag().equals(addressTag)).toList();
       BadgeSetsEvent first = matchingBadgeSetsEventListShouldOnlyBeOne.getFirst();
       return first.getCuratedBadgeAwardCanonicalEventList();
     };

  private BadgeAwardReputationEvent createNewBadgeAwardReputationEvent(FollowSetsEvent followSetsEvent, BadgeSetsEvent badgeSetsEvent) {
    return createBadgeAwardReputationEvent(
       followSetsEvent.getAwardRecipientPublicKey(),
       badgeSetsEvent.getBadgeDefinitionReputationEvent(),
       BigDecimal.ZERO);
  }

  private BadgeAwardReputationEvent calculateBadgeAwardReputationEvent(
     BadgeDefinitionReputationEvent badgeDefinitionReputationEvent,
     List<CuratedBadgeAwardCanonicalEvent> curatedBadgeAwardCanonicalEventList,
     BadgeAwardReputationEvent previousReputationEvent) {
    return reputationCalculationServiceIF.calculateReputationEventRxR(
       previousReputationEvent.getAwardRecipientPublicKey(),
       previousReputationEvent,
       badgeDefinitionReputationEvent.getCuratedFormulaEvents(),
       curatedBadgeAwardCanonicalEventList);
  }

  private BadgeAwardReputationEvent createBadgeAwardReputationEvent(
     PublicKey badgeReceiverPubkey,
     BadgeDefinitionReputationEvent badgeDefinitionReputationEvent,
     BigDecimal score) {
    BadgeAwardReputationEvent badgeAwardReputationEvent = new BadgeAwardReputationEvent(
       superconductorInstanceIdentity,
       badgeReceiverPubkey,
       BADGE_AWARD_REPUTATION_EXTERNAL_IDENTITY_TAG,
       badgeDefinitionReputationEvent,
       score,
       new Relay(superconductorRelayUrl));
    return badgeAwardReputationEvent;
  }

  private void deletePreviousBadgeAwardReputationEvent(EventIF previousReputationEvent) {
    deleteEventServiceIF.processIncomingEvent(
       previousReputationEvent,
       previousReputationEvent.getRelayTag().orElseThrow().getRelay());
  }
}
