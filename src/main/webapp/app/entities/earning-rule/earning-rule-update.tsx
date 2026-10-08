import React, { useEffect } from 'react';
import { Button, Col, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getProductCategories } from 'app/entities/product-category/product-category.reducer';
import { RuleStatus } from 'app/shared/model/enumerations/rule-status.model';

import { createEntity, getEntity, reset, updateEntity } from './earning-rule.reducer';

export const EarningRuleUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const productCategories = useAppSelector(state => state.productCategory.entities);
  const earningRuleEntity = useAppSelector(state => state.earningRule.entity);
  const loading = useAppSelector(state => state.earningRule.loading);
  const updating = useAppSelector(state => state.earningRule.updating);
  const updateSuccess = useAppSelector(state => state.earningRule.updateSuccess);
  const ruleStatusValues = Object.keys(RuleStatus);

  const handleClose = () => {
    navigate(`/earning-rule${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getProductCategories({}));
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
    if (values.amountPerPoint !== undefined && typeof values.amountPerPoint !== 'number') {
      values.amountPerPoint = Number(values.amountPerPoint);
    }
    if (values.version !== undefined && typeof values.version !== 'number') {
      values.version = Number(values.version);
    }

    const entity = {
      ...earningRuleEntity,
      ...values,
      category: productCategories.find(it => it.id.toString() === values.category?.toString()),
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
          status: 'ACTIVE',
          ...earningRuleEntity,
          category: earningRuleEntity?.category?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.earningRule.home.createOrEditLabel" data-cy="EarningRuleCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.earningRule.home.createOrEditLabel">Create or edit a EarningRule</Translate>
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
                  id="earning-rule-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.name')}
                id="earning-rule-name"
                name="name"
                data-cy="name"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.amountPerPoint')}
                id="earning-rule-amountPerPoint"
                name="amountPerPoint"
                data-cy="amountPerPoint"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.timeFrom')}
                id="earning-rule-timeFrom"
                name="timeFrom"
                data-cy="timeFrom"
                type="time"
                placeholder="HH:mm"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.timeTo')}
                id="earning-rule-timeTo"
                name="timeTo"
                data-cy="timeTo"
                type="time"
                placeholder="HH:mm"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.validFrom')}
                id="earning-rule-validFrom"
                name="validFrom"
                data-cy="validFrom"
                type="date"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.validTo')}
                id="earning-rule-validTo"
                name="validTo"
                data-cy="validTo"
                type="date"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.status')}
                id="earning-rule-status"
                name="status"
                data-cy="status"
                type="select"
              >
                {ruleStatusValues.map(ruleStatus => (
                  <option value={ruleStatus} key={ruleStatus}>
                    {translate(`loyaltySystemApp.RuleStatus.${ruleStatus}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('loyaltySystemApp.earningRule.version')}
                id="earning-rule-version"
                name="version"
                data-cy="version"
                type="text"
              />
              <ValidatedField
                id="earning-rule-category"
                name="category"
                data-cy="category"
                label={translate('loyaltySystemApp.earningRule.category')}
                type="select"
              >
                <option value="" key="0" />
                {productCategories
                  ? productCategories.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.name}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/earning-rule" replace variant="info">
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

export default EarningRuleUpdate;
