import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { Translate, getSortState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overrideSortStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC } from 'app/shared/util/pagination.constants';

import { getEntities } from './invoice-rule-hit.reducer';

export const InvoiceRuleHit = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [sortState, setSortState] = useState(overrideSortStateWithQueryParams(getSortState(pageLocation, 'id'), pageLocation.search));

  const invoiceRuleHitList = useAppSelector(state => state.invoiceRuleHit.entities);
  const loading = useAppSelector(state => state.invoiceRuleHit.loading);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        sort: `${sortState.sort},${sortState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?sort=${sortState.sort},${sortState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [sortState.order, sortState.sort]);

  const sort = p => () => {
    setSortState({
      ...sortState,
      order: sortState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handleSyncList = () => {
    sortEntities();
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = sortState.sort;
    const { order } = sortState;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="invoice-rule-hit-heading" data-cy="InvoiceRuleHitHeading">
        <Translate contentKey="loyaltySystemApp.invoiceRuleHit.home.title">Invoice Rule Hits</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.invoiceRuleHit.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/invoice-rule-hit/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.invoiceRuleHit.home.createLabel">Create new Invoice Rule Hit</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {invoiceRuleHitList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.invoiceRuleHit.id">ID</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('matchedAmount')}>
                  <Translate contentKey="loyaltySystemApp.invoiceRuleHit.matchedAmount">Matched Amount</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('matchedAmount')} />
                </th>
                <th className="hand" onClick={sort('rawPoints')}>
                  <Translate contentKey="loyaltySystemApp.invoiceRuleHit.rawPoints">Raw Points</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('rawPoints')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.invoiceRuleHit.invoice">Invoice</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.invoiceRuleHit.rule">Rule</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {invoiceRuleHitList.map(invoiceRuleHit => (
                <tr key={`entity-${invoiceRuleHit.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/invoice-rule-hit/${invoiceRuleHit.id}`} variant="link" size="sm">
                      {invoiceRuleHit.id}
                    </Button>
                  </td>
                  <td>{invoiceRuleHit.matchedAmount}</td>
                  <td>{invoiceRuleHit.rawPoints}</td>
                  <td>
                    {invoiceRuleHit.invoice ? (
                      <Link to={`/invoice/${invoiceRuleHit.invoice.id}`}>{invoiceRuleHit.invoice.invoiceNo}</Link>
                    ) : (
                      ''
                    )}
                  </td>
                  <td>
                    {invoiceRuleHit.rule ? <Link to={`/earning-rule/${invoiceRuleHit.rule.id}`}>{invoiceRuleHit.rule.name}</Link> : ''}
                  </td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button
                        as={Link as any}
                        to={`/invoice-rule-hit/${invoiceRuleHit.id}`}
                        variant="info"
                        size="sm"
                        data-cy="entityDetailsButton"
                      >
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/invoice-rule-hit/${invoiceRuleHit.id}/edit`}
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
                        onClick={() => (globalThis.location.href = `/invoice-rule-hit/${invoiceRuleHit.id}/delete`)}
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
              <Translate contentKey="loyaltySystemApp.invoiceRuleHit.home.notFound">No Invoice Rule Hits found</Translate>
            </div>
          )
        )}
      </div>
    </div>
  );
};

export default InvoiceRuleHit;
