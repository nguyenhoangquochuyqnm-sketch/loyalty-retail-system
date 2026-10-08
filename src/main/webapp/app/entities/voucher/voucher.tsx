import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { JhiItemCount, JhiPagination, TextFormat, Translate, getPaginationState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overridePaginationStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC, ITEMS_PER_PAGE, SORT } from 'app/shared/util/pagination.constants';

import { getEntities } from './voucher.reducer';

export const Voucher = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [paginationState, setPaginationState] = useState(
    overridePaginationStateWithQueryParams(getPaginationState(pageLocation, ITEMS_PER_PAGE, 'id'), pageLocation.search),
  );

  const voucherList = useAppSelector(state => state.voucher.entities);
  const loading = useAppSelector(state => state.voucher.loading);
  const totalItems = useAppSelector(state => state.voucher.totalItems);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        page: paginationState.activePage - 1,
        size: paginationState.itemsPerPage,
        sort: `${paginationState.sort},${paginationState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [paginationState.activePage, paginationState.order, paginationState.sort]);

  useEffect(() => {
    const params = new URLSearchParams(pageLocation.search);
    const page = params.get('page');
    const sort = params.get(SORT);
    if (page && sort) {
      const sortSplit = sort.split(',');
      setPaginationState({
        ...paginationState,
        activePage: +page,
        sort: sortSplit[0],
        order: sortSplit[1],
      });
    }
  }, [pageLocation.search]);

  const sort = p => () => {
    setPaginationState({
      ...paginationState,
      order: paginationState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handlePagination = currentPage =>
    setPaginationState({
      ...paginationState,
      activePage: currentPage,
    });

  const handleSyncList = () => {
    sortEntities();
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = paginationState.sort;
    const { order } = paginationState;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="voucher-heading" data-cy="VoucherHeading">
        <Translate contentKey="loyaltySystemApp.voucher.home.title">Vouchers</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.voucher.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/voucher/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.voucher.home.createLabel">Create new Voucher</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {voucherList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.voucher.id">ID</Translate> <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('code')}>
                  <Translate contentKey="loyaltySystemApp.voucher.code">Code</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('code')} />
                </th>
                <th className="hand" onClick={sort('discountType')}>
                  <Translate contentKey="loyaltySystemApp.voucher.discountType">Discount Type</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('discountType')} />
                </th>
                <th className="hand" onClick={sort('discountValue')}>
                  <Translate contentKey="loyaltySystemApp.voucher.discountValue">Discount Value</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('discountValue')} />
                </th>
                <th className="hand" onClick={sort('minInvoiceAmount')}>
                  <Translate contentKey="loyaltySystemApp.voucher.minInvoiceAmount">Min Invoice Amount</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('minInvoiceAmount')} />
                </th>
                <th className="hand" onClick={sort('status')}>
                  <Translate contentKey="loyaltySystemApp.voucher.status">Status</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('status')} />
                </th>
                <th className="hand" onClick={sort('issuedAt')}>
                  <Translate contentKey="loyaltySystemApp.voucher.issuedAt">Issued At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('issuedAt')} />
                </th>
                <th className="hand" onClick={sort('expiryDate')}>
                  <Translate contentKey="loyaltySystemApp.voucher.expiryDate">Expiry Date</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('expiryDate')} />
                </th>
                <th className="hand" onClick={sort('idempotencyKey')}>
                  <Translate contentKey="loyaltySystemApp.voucher.idempotencyKey">Idempotency Key</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('idempotencyKey')} />
                </th>
                <th className="hand" onClick={sort('lockedAt')}>
                  <Translate contentKey="loyaltySystemApp.voucher.lockedAt">Locked At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('lockedAt')} />
                </th>
                <th className="hand" onClick={sort('lockExpiresAt')}>
                  <Translate contentKey="loyaltySystemApp.voucher.lockExpiresAt">Lock Expires At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('lockExpiresAt')} />
                </th>
                <th className="hand" onClick={sort('usedAt')}>
                  <Translate contentKey="loyaltySystemApp.voucher.usedAt">Used At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('usedAt')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.voucher.reward">Reward</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.voucher.member">Member</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.voucher.invoice">Invoice</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.voucher.cancelledBy">Cancelled By</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {voucherList.map(voucher => (
                <tr key={`entity-${voucher.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/voucher/${voucher.id}`} variant="link" size="sm">
                      {voucher.id}
                    </Button>
                  </td>
                  <td>{voucher.code}</td>
                  <td>
                    <Translate contentKey={`loyaltySystemApp.DiscountType.${voucher.discountType}`} />
                  </td>
                  <td>{voucher.discountValue}</td>
                  <td>{voucher.minInvoiceAmount}</td>
                  <td>
                    <Translate contentKey={`loyaltySystemApp.VoucherStatus.${voucher.status}`} />
                  </td>
                  <td>{voucher.issuedAt ? <TextFormat type="date" value={voucher.issuedAt} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>{voucher.expiryDate ? <TextFormat type="date" value={voucher.expiryDate} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>{voucher.idempotencyKey}</td>
                  <td>{voucher.lockedAt ? <TextFormat type="date" value={voucher.lockedAt} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>
                    {voucher.lockExpiresAt ? <TextFormat type="date" value={voucher.lockExpiresAt} format={APP_DATE_FORMAT} /> : null}
                  </td>
                  <td>{voucher.usedAt ? <TextFormat type="date" value={voucher.usedAt} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>{voucher.reward ? <Link to={`/reward/${voucher.reward.id}`}>{voucher.reward.name}</Link> : ''}</td>
                  <td>{voucher.member ? <Link to={`/member/${voucher.member.id}`}>{voucher.member.qrCode}</Link> : ''}</td>
                  <td>{voucher.invoice ? <Link to={`/invoice/${voucher.invoice.id}`}>{voucher.invoice.invoiceNo}</Link> : ''}</td>
                  <td>
                    {voucher.cancelledBy ? <Link to={`/user-account/${voucher.cancelledBy.id}`}>{voucher.cancelledBy.email}</Link> : ''}
                  </td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button as={Link as any} to={`/voucher/${voucher.id}`} variant="info" size="sm" data-cy="entityDetailsButton">
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/voucher/${voucher.id}/edit?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`}
                        variant="primary"
                        size="sm"
                        data-cy="entityEditButton"
                      >
                        <FontAwesomeIcon icon="pencil-alt" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.edit">Edit</Translate>
                        </span>
                      </Button>
                      <Button
                        onClick={() =>
                          (globalThis.location.href = `/voucher/${voucher.id}/delete?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`)
                        }
                        variant="danger"
                        size="sm"
                        data-cy="entityDeleteButton"
                      >
                        <FontAwesomeIcon icon="trash" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.delete">Delete</Translate>
                        </span>
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        ) : (
          !loading && (
            <div className="alert alert-warning">
              <Translate contentKey="loyaltySystemApp.voucher.home.notFound">No Vouchers found</Translate>
            </div>
          )
        )}
      </div>
      {totalItems ? (
        <div className={voucherList && voucherList.length > 0 ? '' : 'd-none'}>
          <div className="justify-content-center d-flex">
            <JhiItemCount page={paginationState.activePage} total={totalItems} itemsPerPage={paginationState.itemsPerPage} i18nEnabled />
          </div>
          <div className="justify-content-center d-flex">
            <JhiPagination
              activePage={paginationState.activePage}
              onSelect={handlePagination}
              maxButtons={5}
              itemsPerPage={paginationState.itemsPerPage}
              totalItems={totalItems}
            />
          </div>
        </div>
      ) : (
        ''
      )}
    </div>
  );
};

export default Voucher;
