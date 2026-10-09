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

import { getEntities } from './ledger.reducer';

export const Ledger = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [paginationState, setPaginationState] = useState(
    overridePaginationStateWithQueryParams(getPaginationState(pageLocation, ITEMS_PER_PAGE, 'id'), pageLocation.search),
  );

  const ledgerList = useAppSelector(state => state.ledger.entities);
  const loading = useAppSelector(state => state.ledger.loading);
  const totalItems = useAppSelector(state => state.ledger.totalItems);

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
      <h2 id="ledger-heading" data-cy="LedgerHeading">
        <Translate contentKey="loyaltySystemApp.ledger.home.title">Ledgers</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.ledger.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/ledger/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.ledger.home.createLabel">Create new Ledger</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {ledgerList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.ledger.id">ID</Translate> <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('entryType')}>
                  <Translate contentKey="loyaltySystemApp.ledger.entryType">Entry Type</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('entryType')} />
                </th>
                <th className="hand" onClick={sort('pointsDelta')}>
                  <Translate contentKey="loyaltySystemApp.ledger.pointsDelta">Points Delta</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('pointsDelta')} />
                </th>
                <th className="hand" onClick={sort('expiresAt')}>
                  <Translate contentKey="loyaltySystemApp.ledger.expiresAt">Expires At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('expiresAt')} />
                </th>
                <th className="hand" onClick={sort('createdAt')}>
                  <Translate contentKey="loyaltySystemApp.ledger.createdAt">Created At</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('createdAt')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.ledger.wallet">Wallet</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.ledger.invoice">Invoice</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.ledger.voucher">Voucher</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.ledger.referenceLedger">Reference Ledger</Translate>{' '}
                  <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {ledgerList.map(ledger => (
                <tr key={`entity-${ledger.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/ledger/${ledger.id}`} variant="link" size="sm">
                      {ledger.id}
                    </Button>
                  </td>
                  <td>
                    <Translate contentKey={`loyaltySystemApp.LedgerEntryType.${ledger.entryType}`} />
                  </td>
                  <td>{ledger.pointsDelta}</td>
                  <td>{ledger.expiresAt ? <TextFormat type="date" value={ledger.expiresAt} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>{ledger.createdAt ? <TextFormat type="date" value={ledger.createdAt} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>{ledger.wallet ? <Link to={`/wallet/${ledger.wallet.id}`}>{ledger.wallet.id}</Link> : ''}</td>
                  <td>{ledger.invoice ? <Link to={`/invoice/${ledger.invoice.id}`}>{ledger.invoice.invoiceNo}</Link> : ''}</td>
                  <td>{ledger.voucher ? <Link to={`/voucher/${ledger.voucher.id}`}>{ledger.voucher.code}</Link> : ''}</td>
                  <td>
                    {ledger.referenceLedger ? <Link to={`/ledger/${ledger.referenceLedger.id}`}>{ledger.referenceLedger.id}</Link> : ''}
                  </td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button as={Link as any} to={`/ledger/${ledger.id}`} variant="info" size="sm" data-cy="entityDetailsButton">
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/ledger/${ledger.id}/edit?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`}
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
                          (globalThis.location.href = `/ledger/${ledger.id}/delete?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`)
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
              <Translate contentKey="loyaltySystemApp.ledger.home.notFound">No Ledgers found</Translate>
            </div>
          )
        )}
      </div>
      {totalItems ? (
        <div className={ledgerList && ledgerList.length > 0 ? '' : 'd-none'}>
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

export default Ledger;
