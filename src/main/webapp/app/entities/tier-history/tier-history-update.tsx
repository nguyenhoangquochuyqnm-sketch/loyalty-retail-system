import React, { useEffect } from 'react';
import { Button, Col, FormText, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getMembers } from 'app/entities/member/member.reducer';
import { getEntities as getMembershipTiers } from 'app/entities/membership-tier/membership-tier.reducer';
import { TierChangeReason } from 'app/shared/model/enumerations/tier-change-reason.model';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './tier-history.reducer';

export const TierHistoryUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const members = useAppSelector(state => state.member.entities);
  const membershipTiers = useAppSelector(state => state.membershipTier.entities);
  const tierHistoryEntity = useAppSelector(state => state.tierHistory.entity);
  const loading = useAppSelector(state => state.tierHistory.loading);
  const updating = useAppSelector(state => state.tierHistory.updating);
  const updateSuccess = useAppSelector(state => state.tierHistory.updateSuccess);
  const tierChangeReasonValues = Object.keys(TierChangeReason);

  const handleClose = () => {
    navigate('/tier-history');
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getMembers({}));
    dispatch(getMembershipTiers({}));
  }, []);

  useEffect(() => {
    if (updateSuccess) {
      handleClose();
    }
  }, [updateSuccess]);

  const saveEntity = values => {
    if (values.id !== undefined && typeof values.id !== 'number') {
      values.id = Number(values.id);
    }
    if (values.periodSpending !== undefined && typeof values.periodSpending !== 'number') {
      values.periodSpending = Number(values.periodSpending);
    }
    values.changedAt = convertDateTimeToServer(values.changedAt);

    const entity = {
      ...tierHistoryEntity,
      ...values,
      member: members.find(it => it.id.toString() === values.member?.toString()),
      fromTier: membershipTiers.find(it => it.id.toString() === values.fromTier?.toString()),
      toTier: membershipTiers.find(it => it.id.toString() === values.toTier?.toString()),
    };

    if (isNew) {
      dispatch(createEntity(entity));
    } else {
      dispatch(updateEntity(entity));
    }
  };

  const defaultValues = () =>
    isNew
      ? {
          changedAt: displayDefaultDateTime(),
        }
      : {
          reason: 'UPGRADE',
          ...tierHistoryEntity,
          changedAt: convertDateTimeFromServer(tierHistoryEntity.changedAt),
          member: tierHistoryEntity?.member?.id,
          fromTier: tierHistoryEntity?.fromTier?.id,
          toTier: tierHistoryEntity?.toTier?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.tierHistory.home.createOrEditLabel" data-cy="TierHistoryCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.tierHistory.home.createOrEditLabel">Create or edit a TierHistory</Translate>
          </h2>
        </Col>
      </Row>
      <Row className="justify-content-center">
        <Col md="8">
          {loading ? (
            <p>Loading...</p>
          ) : (
            <ValidatedForm mode="all" defaultValues={defaultValues()} onSubmit={saveEntity}>
              {!isNew && (
                <ValidatedField
                  name="id"
                  required
                  readOnly
                  id="tier-history-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.tierHistory.reason')}
                id="tier-history-reason"
                name="reason"
                data-cy="reason"
                type="select"
              >
                {tierChangeReasonValues.map(tierChangeReason => (
                  <option value={tierChangeReason} key={tierChangeReason}>
                    {translate(`loyaltySystemApp.TierChangeReason.${tierChangeReason}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('loyaltySystemApp.tierHistory.periodSpending')}
                id="tier-history-periodSpending"
                name="periodSpending"
                data-cy="periodSpending"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.tierHistory.changedAt')}
                id="tier-history-changedAt"
                name="changedAt"
                data-cy="changedAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                id="tier-history-member"
                name="member"
                data-cy="member"
                label={translate('loyaltySystemApp.tierHistory.member')}
                type="select"
                required
              >
                <option value="" key="0" />
                {members
                  ? members.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.qrCode}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <ValidatedField
                id="tier-history-fromTier"
                name="fromTier"
                data-cy="fromTier"
                label={translate('loyaltySystemApp.tierHistory.fromTier')}
                type="select"
              >
                <option value="" key="0" />
                {membershipTiers
                  ? membershipTiers.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.name}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField
                id="tier-history-toTier"
                name="toTier"
                data-cy="toTier"
                label={translate('loyaltySystemApp.tierHistory.toTier')}
                type="select"
                required
              >
                <option value="" key="0" />
                {membershipTiers
                  ? membershipTiers.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.name}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/tier-history" replace variant="info">
                <FontAwesomeIcon icon="arrow-left" />
                &nbsp;
                <span className="d-none d-md-inline">
                  <Translate contentKey="entity.action.back">Back</Translate>
                </span>
              </Button>
              &nbsp;
              <Button variant="primary" id="save-entity" data-cy="entityCreateSaveButton" type="submit" disabled={updating}>
                <FontAwesomeIcon icon="save" />
                &nbsp;
                <Translate contentKey="entity.action.save">Save</Translate>
              </Button>
            </ValidatedForm>
          )}
        </Col>
      </Row>
    </div>
  );
};

export default TierHistoryUpdate;
