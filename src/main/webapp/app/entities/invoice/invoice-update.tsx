import React, { useEffect } from 'react';
import { Button, Col, FormText, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getMembers } from 'app/entities/member/member.reducer';
import { getEntities as getStores } from 'app/entities/store/store.reducer';
import { getEntities as getUserAccounts } from 'app/entities/user-account/user-account.reducer';
import { InvoiceStatus } from 'app/shared/model/enumerations/invoice-status.model';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './invoice.reducer';

export const InvoiceUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const members = useAppSelector(state => state.member.entities);
  const stores = useAppSelector(state => state.store.entities);
  const userAccounts = useAppSelector(state => state.userAccount.entities);
  const invoiceEntity = useAppSelector(state => state.invoice.entity);
  const loading = useAppSelector(state => state.invoice.loading);
  const updating = useAppSelector(state => state.invoice.updating);
  const updateSuccess = useAppSelector(state => state.invoice.updateSuccess);
  const invoiceStatusValues = Object.keys(InvoiceStatus);

  const handleClose = () => {
    navigate(`/invoice${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getMembers({}));
    dispatch(getStores({}));
    dispatch(getUserAccounts({}));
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
    if (values.grossTotal !== undefined && typeof values.grossTotal !== 'number') {
      values.grossTotal = Number(values.grossTotal);
    }
    if (values.discountAmount !== undefined && typeof values.discountAmount !== 'number') {
      values.discountAmount = Number(values.discountAmount);
    }
    if (values.total !== undefined && typeof values.total !== 'number') {
      values.total = Number(values.total);
    }
    if (values.multiplierSnapshot !== undefined && typeof values.multiplierSnapshot !== 'number') {
      values.multiplierSnapshot = Number(values.multiplierSnapshot);
    }
    values.createdAt = convertDateTimeToServer(values.createdAt);
    values.paidAt = convertDateTimeToServer(values.paidAt);

    const entity = {
      ...invoiceEntity,
      ...values,
      member: members.find(it => it.id.toString() === values.member?.toString()),
      store: stores.find(it => it.id.toString() === values.store?.toString()),
      cashier: userAccounts.find(it => it.id.toString() === values.cashier?.toString()),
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
          createdAt: displayDefaultDateTime(),
          paidAt: displayDefaultDateTime(),
        }
      : {
          status: 'DRAFT',
          ...invoiceEntity,
          createdAt: convertDateTimeFromServer(invoiceEntity.createdAt),
          paidAt: convertDateTimeFromServer(invoiceEntity.paidAt),
          member: invoiceEntity?.member?.id,
          store: invoiceEntity?.store?.id,
          cashier: invoiceEntity?.cashier?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.invoice.home.createOrEditLabel" data-cy="InvoiceCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.invoice.home.createOrEditLabel">Create or edit a Invoice</Translate>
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
                  id="invoice-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.invoiceNo')}
                id="invoice-invoiceNo"
                name="invoiceNo"
                data-cy="invoiceNo"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.status')}
                id="invoice-status"
                name="status"
                data-cy="status"
                type="select"
              >
                {invoiceStatusValues.map(invoiceStatus => (
                  <option value={invoiceStatus} key={invoiceStatus}>
                    {translate(`loyaltySystemApp.InvoiceStatus.${invoiceStatus}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.grossTotal')}
                id="invoice-grossTotal"
                name="grossTotal"
                data-cy="grossTotal"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.discountAmount')}
                id="invoice-discountAmount"
                name="discountAmount"
                data-cy="discountAmount"
                type="text"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.total')}
                id="invoice-total"
                name="total"
                data-cy="total"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.multiplierSnapshot')}
                id="invoice-multiplierSnapshot"
                name="multiplierSnapshot"
                data-cy="multiplierSnapshot"
                type="text"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.createdAt')}
                id="invoice-createdAt"
                name="createdAt"
                data-cy="createdAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.invoice.paidAt')}
                id="invoice-paidAt"
                name="paidAt"
                data-cy="paidAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField
                id="invoice-member"
                name="member"
                data-cy="member"
                label={translate('loyaltySystemApp.invoice.member')}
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
                id="invoice-store"
                name="store"
                data-cy="store"
                label={translate('loyaltySystemApp.invoice.store')}
                type="select"
                required
              >
                <option value="" key="0" />
                {stores
                  ? stores.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.name}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <ValidatedField
                id="invoice-cashier"
                name="cashier"
                data-cy="cashier"
                label={translate('loyaltySystemApp.invoice.cashier')}
                type="select"
                required
              >
                <option value="" key="0" />
                {userAccounts
                  ? userAccounts.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.email}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/invoice" replace variant="info">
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

export default InvoiceUpdate;
