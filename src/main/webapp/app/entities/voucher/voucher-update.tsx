import React, { useEffect } from 'react';
import { Button, Col, FormText, Row } from 'react-bootstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getInvoices } from 'app/entities/invoice/invoice.reducer';
import { getEntities as getMembers } from 'app/entities/member/member.reducer';
import { getEntities as getRewards } from 'app/entities/reward/reward.reducer';
import { getEntities as getUserAccounts } from 'app/entities/user-account/user-account.reducer';
import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { VoucherStatus } from 'app/shared/model/enumerations/voucher-status.model';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './voucher.reducer';

export const VoucherUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const rewards = useAppSelector(state => state.reward.entities);
  const members = useAppSelector(state => state.member.entities);
  const invoices = useAppSelector(state => state.invoice.entities);
  const userAccounts = useAppSelector(state => state.userAccount.entities);
  const voucherEntity = useAppSelector(state => state.voucher.entity);
  const loading = useAppSelector(state => state.voucher.loading);
  const updating = useAppSelector(state => state.voucher.updating);
  const updateSuccess = useAppSelector(state => state.voucher.updateSuccess);
  const discountTypeValues = Object.keys(DiscountType);
  const voucherStatusValues = Object.keys(VoucherStatus);

  const handleClose = () => {
    navigate(`/voucher${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getRewards({}));
    dispatch(getMembers({}));
    dispatch(getInvoices({}));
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
    if (values.discountValue !== undefined && typeof values.discountValue !== 'number') {
      values.discountValue = Number(values.discountValue);
    }
    if (values.minInvoiceAmount !== undefined && typeof values.minInvoiceAmount !== 'number') {
      values.minInvoiceAmount = Number(values.minInvoiceAmount);
    }
    values.issuedAt = convertDateTimeToServer(values.issuedAt);
    values.expiryDate = convertDateTimeToServer(values.expiryDate);
    values.lockedAt = convertDateTimeToServer(values.lockedAt);
    values.lockExpiresAt = convertDateTimeToServer(values.lockExpiresAt);
    values.usedAt = convertDateTimeToServer(values.usedAt);

    const entity = {
      ...voucherEntity,
      ...values,
      reward: rewards.find(it => it.id.toString() === values.reward?.toString()),
      member: members.find(it => it.id.toString() === values.member?.toString()),
      invoice: invoices.find(it => it.id.toString() === values.invoice?.toString()),
      cancelledBy: userAccounts.find(it => it.id.toString() === values.cancelledBy?.toString()),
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
          issuedAt: displayDefaultDateTime(),
          expiryDate: displayDefaultDateTime(),
          lockedAt: displayDefaultDateTime(),
          lockExpiresAt: displayDefaultDateTime(),
          usedAt: displayDefaultDateTime(),
        }
      : {
          discountType: 'PERCENT',
          status: 'ACTIVE',
          ...voucherEntity,
          issuedAt: convertDateTimeFromServer(voucherEntity.issuedAt),
          expiryDate: convertDateTimeFromServer(voucherEntity.expiryDate),
          lockedAt: convertDateTimeFromServer(voucherEntity.lockedAt),
          lockExpiresAt: convertDateTimeFromServer(voucherEntity.lockExpiresAt),
          usedAt: convertDateTimeFromServer(voucherEntity.usedAt),
          reward: voucherEntity?.reward?.id,
          member: voucherEntity?.member?.id,
          invoice: voucherEntity?.invoice?.id,
          cancelledBy: voucherEntity?.cancelledBy?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="loyaltySystemApp.voucher.home.createOrEditLabel" data-cy="VoucherCreateUpdateHeading">
            <Translate contentKey="loyaltySystemApp.voucher.home.createOrEditLabel">Create or edit a Voucher</Translate>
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
                  id="voucher-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.code')}
                id="voucher-code"
                name="code"
                data-cy="code"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.discountType')}
                id="voucher-discountType"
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
                label={translate('loyaltySystemApp.voucher.discountValue')}
                id="voucher-discountValue"
                name="discountValue"
                data-cy="discountValue"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.minInvoiceAmount')}
                id="voucher-minInvoiceAmount"
                name="minInvoiceAmount"
                data-cy="minInvoiceAmount"
                type="text"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.status')}
                id="voucher-status"
                name="status"
                data-cy="status"
                type="select"
              >
                {voucherStatusValues.map(voucherStatus => (
                  <option value={voucherStatus} key={voucherStatus}>
                    {translate(`loyaltySystemApp.VoucherStatus.${voucherStatus}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.issuedAt')}
                id="voucher-issuedAt"
                name="issuedAt"
                data-cy="issuedAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.expiryDate')}
                id="voucher-expiryDate"
                name="expiryDate"
                data-cy="expiryDate"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.idempotencyKey')}
                id="voucher-idempotencyKey"
                name="idempotencyKey"
                data-cy="idempotencyKey"
                type="text"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.lockedAt')}
                id="voucher-lockedAt"
                name="lockedAt"
                data-cy="lockedAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.lockExpiresAt')}
                id="voucher-lockExpiresAt"
                name="lockExpiresAt"
                data-cy="lockExpiresAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField
                label={translate('loyaltySystemApp.voucher.usedAt')}
                id="voucher-usedAt"
                name="usedAt"
                data-cy="usedAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField
                id="voucher-reward"
                name="reward"
                data-cy="reward"
                label={translate('loyaltySystemApp.voucher.reward')}
                type="select"
                required
              >
                <option value="" key="0" />
                {rewards
                  ? rewards.map(otherEntity => (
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
                id="voucher-member"
                name="member"
                data-cy="member"
                label={translate('loyaltySystemApp.voucher.member')}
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
                id="voucher-invoice"
                name="invoice"
                data-cy="invoice"
                label={translate('loyaltySystemApp.voucher.invoice')}
                type="select"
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
              <ValidatedField
                id="voucher-cancelledBy"
                name="cancelledBy"
                data-cy="cancelledBy"
                label={translate('loyaltySystemApp.voucher.cancelledBy')}
                type="select"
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
              <Button as={Link as any} id="cancel-save" data-cy="entityCreateCancelButton" to="/voucher" replace variant="info">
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

export default VoucherUpdate;
