package com.prosilion.superconductor.autoconfigure.curation.calculator;

import com.prosilion.nostr.NostrException;
import com.prosilion.nostr.event.curated.BadgeAwardReputationEvent;
import com.prosilion.nostr.event.curated.BadgeDefinitionReputationEvent;
import com.prosilion.nostr.event.curated.CuratedBadgeAwardCanonicalEvent;
import com.prosilion.nostr.event.curated.CuratedFormulaEvent;
import com.prosilion.nostr.event.internal.Relay;
import com.prosilion.nostr.tag.ExternalIdentityTag;
import com.prosilion.nostr.user.Identity;
import com.prosilion.nostr.user.PublicKey;
import lombok.NonNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class ReputationCalculator implements ReputationCalculatorIF {
  private final Identity instanceIdentity;
  private final String relayUrl;

  public ReputationCalculator(
     @NonNull Identity superconductorInstanceIdentity,
     @NonNull String superconductorRelayUrl) {
    this.instanceIdentity = superconductorInstanceIdentity;
    this.relayUrl = superconductorRelayUrl;
  }

  public BadgeAwardReputationEvent calculateUpdatedReputationEvent(
     @NonNull PublicKey voteReceiverPubkey,
     @NonNull BadgeAwardReputationEvent previousReputationEvent,
     @NonNull List<CuratedFormulaEvent> curatedFormulaEventList,
     @NonNull List<CuratedBadgeAwardCanonicalEvent> curatedBadgeAwardCanonicalEventList) throws NostrException {
    if (curatedFormulaEventList.isEmpty())
      throw new NostrException("calculateUpdatedReputationEvent received empty List<CuratedFormulaEvent>");
    return createReputationEvent(
       voteReceiverPubkey,
       calculateReputationEventScore(
          curatedFormulaEventList.stream()
             .filter(curatedFormulaEvent ->
                contains(curatedBadgeAwardCanonicalEventList, curatedFormulaEvent)),
          previousReputationEvent),
       previousReputationEvent.getExternalIdentityTag(),
       previousReputationEvent.getBadgeDefinitionEvent());
  }

  private boolean contains(@NonNull List<CuratedBadgeAwardCanonicalEvent> curatedBadgeAwardCanonicalEventList, CuratedFormulaEvent curatedFormulaEvent) {
    return curatedBadgeAwardCanonicalEventList.stream()
       .map(curatedBadgeAwardCanonicalEvent ->
          String.valueOf(
             Objects.hash(
                curatedBadgeAwardCanonicalEvent.getAddressTag().getIdentifierTag().getUuid(),
                curatedFormulaEvent.getAddressTag().getIdentifierTag().getUuid())))
       .toList().contains(curatedFormulaEvent.getIdentifierTag().getUuid());
  }

  private String calculateReputationEventScore(Stream<CuratedFormulaEvent> formulaEvents, BadgeAwardReputationEvent previousReputationEvent) {
    return formulaEvents.map(CuratedFormulaEvent::getFormula).reduce(previousReputationEvent.getScore(), ExpressionCalculator::calculate);
  }

  private BadgeAwardReputationEvent createReputationEvent(
     @NonNull PublicKey badgeReceiverPubkey,
     @NonNull String score,
     @NonNull ExternalIdentityTag externalIdentityTag,
     @NonNull BadgeDefinitionReputationEvent badgeDefinitionReputationEvent) throws NostrException {
    BadgeAwardReputationEvent badgeAwardReputationEvent = new BadgeAwardReputationEvent(
       instanceIdentity,
       badgeReceiverPubkey,
       externalIdentityTag,
       badgeDefinitionReputationEvent,
       new BigDecimal(score),
       new Relay(relayUrl));
    return badgeAwardReputationEvent;
  }

  @Override
  public String getFullyQualifiedCalculatorName() {
    return getClass().getName();
  }
}
