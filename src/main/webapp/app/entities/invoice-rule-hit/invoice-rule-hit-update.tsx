import React, { useEffect } from 'react';
import { Button, Col, FormText, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getEarningRules } from 'app/entities/earning-rule/earning-rule.reducer';
import { getEntities as getInvoices } from 'app/entities/invoice/invoice.reducer';

import { createEntity, getEntity, reset, updateEntity } from './invoice-rule-hit.reducer';

export const InvoiceRuleHitUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const invoices = useAppSelector(state => state.invoice.entities);
  const earningRules = useAppSelector(state => state.earningRule.entities);
  const invoiceRuleHitEntity = useAppSelector(state => state.invoiceRuleHit.entity);
  const loading = useAppSelector(state => state.invoiceRuleHit.loading);
  const updating = useAppSelector(state => state.invoiceRuleHit.updating);
  const updateSuccess = useAppSelector(state => state.invoiceRuleHit.updateSuccess);

  const handleClose = () => {
    navigate('/invoice-rule-hit');
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getInvoices({}));
    dispatch(getEarningRules({}));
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
    if (values.matchedAmount !== undefined && typeof values.matchedAmount !== 'number') {
      values.matchedAmount = Number(values.matchedAmount);
    }
    if (values.rawPoints !== undefined && typeof values.rawPoints !== 'number') {
      values.rawPoints = Number(values.rawPoints);
    }

    const entity = {
      ...invoiceRuleHitEntity,
      ...values,
      invoice: invoices.find(it => it.id.toString() === values.invoice?.toString()),
      rule: earningRules.find(it => it.id.toString() === values.rule?.toString()),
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
          ...invoiceRuleHitEntity,
          invoice: invoiceRuleHitEntity?.invoice?.id,
          rule: invoiceRuleHitEntity?.rule?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.invoiceRuleHit.home.createOrEditLabel" data-cy="InvoiceRuleHitCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.invoiceRuleHit.home.createOrEditLabel">Create or edit a InvoiceRuleHit</Translate>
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
                  id="invoice-rule-hit-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.invoiceRuleHit.matchedAmount')}
                id="invoice-rule-hit-matchedAmount"
                name="matchedAmount"
                data-cy="matchedAmount"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.invoiceRuleHit.rawPoints')}
                id="invoice-rule-hit-rawPoints"
                name="rawPoints"
                data-cy="rawPoints"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                id="invoice-rule-hit-invoice"
                name="invoice"
                data-cy="invoice"
                label={translate('loyaltySystemApp.invoiceRuleHit.invoice')}
                type="select"
                required
              >
                <option value="" key="0" />
                {invoices
                  ? invoices.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.invoiceNo}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <ValidatedField
                id="invoice-rule-hit-rule"
                name="rule"
                data-cy="rule"
                label={translate('loyaltySystemApp.invoiceRuleHit.rule')}
                type="select"
                required
              >
                <option value="" key="0" />
                {earningRules
                  ? earningRules.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.name}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/invoice-rule-hit" replace variant="info">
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

export default InvoiceRuleHitUpdate;
