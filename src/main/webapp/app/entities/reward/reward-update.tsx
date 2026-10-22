import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { RewardStatus } from 'app/shared/model/enumerations/reward-status.model';

import { createEntity, getEntity, reset, updateEntity } from './reward.reducer';

export const RewardUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const rewardEntity = useAppSelector(state => state.reward.entity);
  const loading = useAppSelector(state => state.reward.loading);
  const updating = useAppSelector(state => state.reward.updating);
  const updateSuccess = useAppSelector(state => state.reward.updateSuccess);
  const discountTypeValues = Object.keys(DiscountType);
  const rewardStatusValues = Object.keys(RewardStatus);

  const handleClose = () => {
    navigate(`/reward${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }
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
    if (values.discountValue !== undefined && typeof values.discountValue !== 'number') {
      values.discountValue = Number(values.discountValue);
    }
    if (values.minInvoiceAmount !== undefined && typeof values.minInvoiceAmount !== 'number') {
      values.minInvoiceAmount = Number(values.minInvoiceAmount);
    }
    if (values.pointsRequired !== undefined && typeof values.pointsRequired !== 'number') {
      values.pointsRequired = Number(values.pointsRequired);
    }
    if (values.stockQuantity !== undefined && typeof values.stockQuantity !== 'number') {
      values.stockQuantity = Number(values.stockQuantity);
    }
    if (values.validityDays !== undefined && typeof values.validityDays !== 'number') {
      values.validityDays = Number(values.validityDays);
    }
    if (values.version !== undefined && typeof values.version !== 'number') {
      values.version = Number(values.version);
    }

    const entity = {
      ...rewardEntity,
      ...values,
    };

    if (isNew) {
      dispatch(createEntity(entity));
    } else {
      dispatch(updateEntity(entity));
    }
  };

  const defaultValues = () =>
    isNew
      ? {}
      : {
          discountType: 'PERCENT',
          status: 'ACTIVE',
          ...rewardEntity,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.reward.home.createOrEditLabel" data-cy="RewardCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.reward.home.createOrEditLabel">Create or edit a Reward</Translate>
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
                  id="reward-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.reward.name')}
                id="reward-name"
                name="name"
                data-cy="name"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.reward.description')}
                id="reward-description"
                name="description"
                data-cy="description"
                type="text"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.reward.discountType')}
                id="reward-discountType"
                name="discountType"
                data-cy="discountType"
                type="select"
              >
                {discountTypeValues.map(discountType => (
                  <option value={discountType} key={discountType}>
                    {translate(`loyaltySystemApp.DiscountType.${discountType}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('loyaltySystemApp.reward.discountValue')}
                id="reward-discountValue"
                name="discountValue"
                data-cy="discountValue"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.reward.minInvoiceAmount')}
                id="reward-minInvoiceAmount"
                name="minInvoiceAmount"
                data-cy="minInvoiceAmount"
                type="text"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.reward.pointsRequired')}
                id="reward-pointsRequired"
                name="pointsRequired"
                data-cy="pointsRequired"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.reward.stockQuantity')}
                id="reward-stockQuantity"
                name="stockQuantity"
                data-cy="stockQuantity"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.reward.validityDays')}
                id="reward-validityDays"
                name="validityDays"
                data-cy="validityDays"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.reward.status')}
                id="reward-status"
                name="status"
                data-cy="status"
                type="select"
              >
                {rewardStatusValues.map(rewardStatus => (
                  <option value={rewardStatus} key={rewardStatus}>
                    {translate(`loyaltySystemApp.RewardStatus.${rewardStatus}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('loyaltySystemApp.reward.version')}
                id="reward-version"
                name="version"
                data-cy="version"
                type="text"
              />
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/reward" replace variant="info">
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

export default RewardUpdate;
