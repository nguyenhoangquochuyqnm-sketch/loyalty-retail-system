import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { createEntity, getEntity, reset, updateEntity } from './membership-tier.reducer';

export const MembershipTierUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const membershipTierEntity = useAppSelector(state => state.membershipTier.entity);
  const loading = useAppSelector(state => state.membershipTier.loading);
  const updating = useAppSelector(state => state.membershipTier.updating);
  const updateSuccess = useAppSelector(state => state.membershipTier.updateSuccess);

  const handleClose = () => {
    navigate('/membership-tier');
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
    if (values.rankOrder !== undefined && typeof values.rankOrder !== 'number') {
      values.rankOrder = Number(values.rankOrder);
    }
    if (values.threshold !== undefined && typeof values.threshold !== 'number') {
      values.threshold = Number(values.threshold);
    }
    if (values.pointMultiplier !== undefined && typeof values.pointMultiplier !== 'number') {
      values.pointMultiplier = Number(values.pointMultiplier);
    }
    if (values.evaluationMonths !== undefined && typeof values.evaluationMonths !== 'number') {
      values.evaluationMonths = Number(values.evaluationMonths);
    }
    if (values.version !== undefined && typeof values.version !== 'number') {
      values.version = Number(values.version);
    }

    const entity = {
      ...membershipTierEntity,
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
          ...membershipTierEntity,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.membershipTier.home.createOrEditLabel" data-cy="MembershipTierCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.membershipTier.home.createOrEditLabel">Create or edit a MembershipTier</Translate>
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
                  id="membership-tier-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.name')}
                id="membership-tier-name"
                name="name"
                data-cy="name"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.rankOrder')}
                id="membership-tier-rankOrder"
                name="rankOrder"
                data-cy="rankOrder"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.threshold')}
                id="membership-tier-threshold"
                name="threshold"
                data-cy="threshold"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.pointMultiplier')}
                id="membership-tier-pointMultiplier"
                name="pointMultiplier"
                data-cy="pointMultiplier"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.evaluationMonths')}
                id="membership-tier-evaluationMonths"
                name="evaluationMonths"
                data-cy="evaluationMonths"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.benefits')}
                id="membership-tier-benefits"
                name="benefits"
                data-cy="benefits"
                type="text"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.isActive')}
                id="membership-tier-isActive"
                name="isActive"
                data-cy="isActive"
                check
                type="checkbox"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.membershipTier.version')}
                id="membership-tier-version"
                name="version"
                data-cy="version"
                type="text"
              />
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/membership-tier" replace variant="info">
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

export default MembershipTierUpdate;
